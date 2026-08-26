package com.ikal.ops.hr.domain;
import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.*;
import java.util.*;
@Entity @Table(name="hr_request_messages")
public class HRRequestMessage extends IkalScopedEntity {
 @Column(name="hr_request_id",nullable=false,updatable=false) private UUID hrRequestId;
 @Column(name="author_user_id",nullable=false,updatable=false) private UUID authorUserId;
 @Column(name="body",nullable=false,length=4000) private String body;
 protected HRRequestMessage(){}
 public HRRequestMessage(UUID companyId,UUID requestId,UUID authorId,String body){super(companyId);this.hrRequestId=Objects.requireNonNull(requestId);this.authorUserId=Objects.requireNonNull(authorId);if(body==null||body.isBlank()||body.length()>4000||DangerousHtmlDetection.containsDangerousHtml(body))throw new IllegalArgumentException("body is invalid");this.body=body.trim();}
 public UUID getHrRequestId(){return hrRequestId;} public UUID getAuthorUserId(){return authorUserId;} public String getBody(){return body;}
}
