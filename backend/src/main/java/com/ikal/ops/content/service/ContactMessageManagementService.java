package com.ikal.ops.content.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.ContactMessage;
import com.ikal.ops.content.domain.ContentCommandReceipt;
import com.ikal.ops.content.dto.ManagementContactMessageDetail;
import com.ikal.ops.content.repository.ContactMessageRepository;
import com.ikal.ops.content.repository.ContentCommandReceiptRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContactMessageManagementService {
    private final ContactMessageRepository messages; private final ContentCommandReceiptRepository receipts;
    private final PermissionService permissions; private final AuditService audits; private final Clock clock;
    public ContactMessageManagementService(ContactMessageRepository messages,ContentCommandReceiptRepository receipts,
            PermissionService permissions,AuditService audits,Clock clock){this.messages=messages;this.receipts=receipts;this.permissions=permissions;this.audits=audits;this.clock=clock;}

    @Transactional(readOnly=true)
    public ManagementContactMessageDetail get(UUID id,CurrentUser user){authorize(user,ManagementContactMessageSearchService.READ_PERMISSION);return ManagementContactMessageDetail.from(load(id,user));}

    @Transactional
    public ManagementContactMessageDetail resolve(UUID id,String note,String key,CurrentUser user){
        authorize(user,"content.manage");String normalized=note==null?"":note.trim();if(normalized.isEmpty()||normalized.length()>1000)throw new IllegalArgumentException("resolutionNote is required and must not exceed 1000 characters");
        String fp=fingerprint("resolve-contact-message:"+id,normalized);UUID replay=replay(user,key,"resolve-contact-message",fp);if(replay!=null)return ManagementContactMessageDetail.from(load(replay,user));
        ContactMessage message=load(id,user);message.resolve(user.userId(),clock.instant(),normalized);message.markUpdated(user.userId());messages.save(message);
        receipts.save(new ContentCommandReceipt(user.ikalCompanyId(),requireKey(key),"resolve-contact-message",fp,id));
        audits.record(AuditCommand.of(user.ikalCompanyId(),null,user.userId(),"content.contact_message.resolved","CONTACT_MESSAGE",id));return ManagementContactMessageDetail.from(message);
    }
    private ContactMessage load(UUID id,CurrentUser user){return messages.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id,user.ikalCompanyId()).orElseThrow(()->NotFoundOrAccessDeniedException.forResource("contact_message"));}
    private void authorize(CurrentUser user,String permission){permissions.require(user,permission,RequiredScope.ikalCompany(user.ikalCompanyId()));}
    private UUID replay(CurrentUser user,String key,String operation,String fp){String normalized=requireKey(key);return receipts.findByCompanyIdAndKey(user.ikalCompanyId(),normalized).map(r->{if(!r.getOperation().equals(operation)||!r.getFingerprint().equals(fp))throw new IllegalStateException("Idempotency-Key was reused with a different content command");return r.getResourceId();}).orElse(null);}
    private static String requireKey(String key){if(key==null||!key.trim().matches("[A-Za-z0-9._:-]{8,128}"))throw new IllegalArgumentException("Idempotency-Key is required and must be 8-128 safe characters");return key.trim();}
    private static String fingerprint(String operation,String request){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((operation+"|"+request).getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
}
