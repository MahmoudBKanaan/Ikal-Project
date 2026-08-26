package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RecruitmentWorkflowDomainTest {
    @Test
    void questionValidatesChoiceOptionsAndSupportsReorder() {
        JobQuestion question=new JobQuestion(UUID.randomUUID(),UUID.randomUUID(),"Availability?","التفرغ؟",JobQuestionResponseType.SINGLE_CHOICE,true,List.of("Yes","No"),3);
        question.changeSortOrder(0);
        assertThat(question.getSortOrder()).isZero();
        assertThatThrownBy(()->question.update("Question","سؤال",JobQuestionResponseType.SINGLE_CHOICE,true,List.of("Only"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void completedInterviewIsTerminal() {
        Interview interview=new Interview(UUID.randomUUID(),UUID.randomUUID(),Instant.parse("2026-09-01T09:00:00Z"),"Riyadh HQ",null,null);
        interview.update(interview.getScheduledAt(),"Riyadh HQ",null,"Completed",InterviewStatus.COMPLETED);
        assertThat(interview.getStatus()).isEqualTo(InterviewStatus.COMPLETED);
        assertThatThrownBy(()->interview.update(interview.getScheduledAt(),"Another room",null,null,InterviewStatus.COMPLETED)).isInstanceOf(IllegalStateException.class);
    }
}
