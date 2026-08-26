package com.ikal.ops.content.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.*;
import com.ikal.ops.content.dto.ContentManagementDtos.*;
import com.ikal.ops.content.repository.*;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContentWorkflowService {
    private final PageRepository pages; private final ContentBlockRepository blocks;
    private final FAQRepository faqs; private final LegalDocumentRepository legalDocuments;
    private final ContentCommandReceiptRepository receipts; private final ContentManagementService management;
    private final LegalDocumentPublicationService legalPublication; private final PermissionService permissions;
    private final AuditService audits; private final Clock clock;

    public ContentWorkflowService(PageRepository pages, ContentBlockRepository blocks, FAQRepository faqs,
            LegalDocumentRepository legalDocuments, ContentCommandReceiptRepository receipts,
            ContentManagementService management, LegalDocumentPublicationService legalPublication,
            PermissionService permissions, AuditService audits, Clock clock) {
        this.pages=pages;this.blocks=blocks;this.faqs=faqs;this.legalDocuments=legalDocuments;
        this.receipts=receipts;this.management=management;this.legalPublication=legalPublication;
        this.permissions=permissions;this.audits=audits;this.clock=clock;
    }

    @Transactional(readOnly=true)
    public PageDetailResponse getPage(UUID id,CurrentUser user){authorizeAny(user,"content.manage","content.publish","content.preview");return detail(loadPage(id));}

    @Transactional
    public ContentBlockResponse createBlock(UUID pageId,ContentBlockCreateRequest request,String key,CurrentUser user){
        authorize(user,"content.manage");String fp=fingerprint("create-block:"+pageId,request);UUID replay=replay(user,key,"create-block",fp);
        if(replay!=null)return ContentBlockResponse.from(loadBlock(replay));
        ContentBlock saved=management.createContentBlock(pageId,request.blockKey(),request.contentEn(),request.contentAr(),request.type(),request.sortOrder(),user);
        receipt(user,key,"create-block",fp,saved.getId());return ContentBlockResponse.from(saved);
    }

    @Transactional
    public ContentBlockResponse updateBlock(UUID id,ContentBlockUpdateRequest request,String key,CurrentUser user){
        authorize(user,"content.manage");String fp=fingerprint("update-block:"+id,request);UUID replay=replay(user,key,"update-block",fp);
        if(replay!=null)return ContentBlockResponse.from(loadBlock(replay));
        ContentBlock saved=management.updateContentBlock(id,request.blockKey(),request.contentEn(),request.contentAr(),request.type(),request.sortOrder(),request.version(),user);
        receipt(user,key,"update-block",fp,id);return ContentBlockResponse.from(saved);
    }

    @Transactional
    public PageDetailResponse reorder(UUID pageId,ContentBlockReorderRequest request,String key,CurrentUser user){
        authorize(user,"content.manage");Page page=loadPage(pageId);String fp=fingerprint("reorder-blocks:"+pageId,request);UUID replay=replay(user,key,"reorder-blocks",fp);if(replay!=null)return detail(loadPage(replay));
        List<ContentBlock> current=blocks.findAllByPageIdAndDeletedAtIsNullOrderBySortOrderAsc(pageId);
        List<UUID> requested=List.copyOf(request.blockIds());Set<UUID> ids=new HashSet<>(requested);
        if(ids.size()!=requested.size()||current.size()!=requested.size()||!ids.equals(current.stream().map(ContentBlock::getId).collect(java.util.stream.Collectors.toSet())))throw new IllegalArgumentException("blockIds must contain every page block exactly once");
        Map<UUID,ContentBlock> byId=current.stream().collect(java.util.stream.Collectors.toMap(ContentBlock::getId,java.util.function.Function.identity()));
        for(int index=0;index<requested.size();index++){ContentBlock block=byId.get(requested.get(index));block.changeSortOrder(index);block.markUpdated(user.userId());}
        blocks.saveAll(current);audits.record(AuditCommand.of(user.ikalCompanyId(),null,user.userId(),"content.blocks.reordered","PAGE",pageId));receipt(user,key,"reorder-blocks",fp,pageId);return detail(page);
    }

    @Transactional
    public PagePreviewResponse preview(UUID pageId,String key,CurrentUser user){
        authorize(user,"content.preview");Page page=loadPage(pageId);String fp=fingerprint("preview-page:"+pageId,page.getVersion());UUID replay=replay(user,key,"preview-page",fp);if(replay==null)receipt(user,key,"preview-page",fp,pageId);
        audits.record(AuditCommand.of(user.ikalCompanyId(),null,user.userId(),"content.page.previewed","PAGE",pageId));
        PageDetailResponse detail=detail(page);return new PagePreviewResponse(detail.page(),detail.blocks(),clock.instant());
    }

    @Transactional
    public PageResponse publishPage(UUID id,String key,CurrentUser user){
        authorize(user,"content.publish");String fp=fingerprint("publish-page:"+id,"");UUID replay=replay(user,key,"publish-page",fp);if(replay!=null)return PageResponse.from(loadPage(replay));
        Page page=loadPage(id);PageStatus before=page.getStatus();if(before!=PageStatus.PUBLISHED){page.publish(clock.instant());page.markUpdated(user.userId());pages.save(page);audits.recordPublicContentPublished(user.ikalCompanyId(),null,user.userId(),id,"PAGE",before.name());}
        receipt(user,key,"publish-page",fp,id);return PageResponse.from(page);
    }

    @Transactional
    public PageResponse unpublishPage(UUID id,String key,CurrentUser user){
        authorize(user,"content.publish");String fp=fingerprint("unpublish-page:"+id,"");UUID replay=replay(user,key,"unpublish-page",fp);if(replay!=null)return PageResponse.from(loadPage(replay));
        Page page=loadPage(id);if(page.getStatus()!=PageStatus.DRAFT){page.moveToDraft();page.markUpdated(user.userId());pages.save(page);audits.record(AuditCommand.of(user.ikalCompanyId(),null,user.userId(),"content.page.unpublished","PAGE",id));}
        receipt(user,key,"unpublish-page",fp,id);return PageResponse.from(page);
    }

    @Transactional
    public FaqResponse publishFaq(UUID id,String key,CurrentUser user){
        authorize(user,"content.publish");String fp=fingerprint("publish-faq:"+id,"");UUID replay=replay(user,key,"publish-faq",fp);if(replay!=null)return FaqResponse.from(loadFaq(replay));
        FAQ faq=loadFaq(id);FAQStatus before=faq.getStatus();if(before!=FAQStatus.ACTIVE){faq.activate();faq.markUpdated(user.userId());faqs.save(faq);}
        receipt(user,key,"publish-faq",fp,id);if(before!=FAQStatus.ACTIVE)audits.recordPublicContentPublished(user.ikalCompanyId(),null,user.userId(),id,"FAQ",before.name());return FaqResponse.from(faq);
    }

    @Transactional
    public LegalDocumentResponse publishLegal(UUID id,String key,CurrentUser user){
        authorize(user,"legal.publish");String fp=fingerprint("publish-legal:"+id,"");UUID replay=replay(user,key,"publish-legal",fp);if(replay!=null)return LegalDocumentResponse.from(loadLegal(replay));
        LegalDocument published=legalPublication.publish(id,user);receipt(user,key,"publish-legal",fp,id);return LegalDocumentResponse.from(published);
    }

    private PageDetailResponse detail(Page page){return new PageDetailResponse(PageResponse.from(page),blocks.findAllByPageIdAndDeletedAtIsNullOrderBySortOrderAsc(page.getId()).stream().map(ContentBlockResponse::from).toList());}
    private Page loadPage(UUID id){return pages.findByIdAndDeletedAtIsNull(id).orElseThrow(()->missing("page"));}
    private ContentBlock loadBlock(UUID id){return blocks.findByIdAndDeletedAtIsNull(id).orElseThrow(()->missing("content_block"));}
    private FAQ loadFaq(UUID id){return faqs.findByIdAndDeletedAtIsNull(id).orElseThrow(()->missing("faq"));}
    private LegalDocument loadLegal(UUID id){return legalDocuments.findByIdAndDeletedAtIsNull(id).orElseThrow(()->missing("legal_document"));}
    private void authorize(CurrentUser user,String permission){permissions.require(user,permission,RequiredScope.ikalCompany(user.ikalCompanyId()));}
    private void authorizeAny(CurrentUser user,String... permission){permissions.requireAny(user,List.of(permission),RequiredScope.ikalCompany(user.ikalCompanyId()));}
    private UUID replay(CurrentUser user,String key,String operation,String fp){String normalized=requireKey(key);return receipts.findByCompanyIdAndKey(user.ikalCompanyId(),normalized).map(r->{if(!r.getOperation().equals(operation)||!r.getFingerprint().equals(fp))throw new IllegalStateException("Idempotency-Key was reused with a different content command");return r.getResourceId();}).orElse(null);}
    private void receipt(CurrentUser user,String key,String operation,String fp,UUID id){receipts.save(new ContentCommandReceipt(user.ikalCompanyId(),requireKey(key),operation,fp,id));}
    private static String requireKey(String key){if(key==null||!key.trim().matches("[A-Za-z0-9._:-]{8,128}"))throw new IllegalArgumentException("Idempotency-Key is required and must be 8-128 safe characters");return key.trim();}
    private static String fingerprint(String operation,Object request){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((operation+"|"+Objects.toString(request,"")).getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
    private static NotFoundOrAccessDeniedException missing(String resource){return NotFoundOrAccessDeniedException.forResource(resource);}
}
