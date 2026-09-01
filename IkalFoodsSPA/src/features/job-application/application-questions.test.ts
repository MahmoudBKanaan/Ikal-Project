import {
  missingRequiredQuestionIds,
  normalizeApplicationQuestions,
  toQuestionAnswerWriteBody,
} from './application-questions';

describe('published application questions', () => {
  const questions = normalizeApplicationQuestions([
    {
      id: 'question-2',
      prompt: 'Available shifts',
      responseType: 'MULTIPLE_CHOICE',
      required: true,
      options: ['Morning', 'Evening'],
      sortOrder: 2,
    },
    {
      id: 'question-1',
      prompt: 'Why Ikal?',
      responseType: 'LONG_TEXT',
      required: true,
      options: [],
      sortOrder: 1,
    },
  ]);

  it('orders the published schema and identifies unanswered required questions', () => {
    expect(questions.map((question) => question.id)).toEqual(['question-1', 'question-2']);
    expect(
      missingRequiredQuestionIds(questions, { 'question-1': ['The mission matters.'] }),
    ).toEqual(['question-2']);
  });

  it('builds the answer payload and omits unanswered optional values', () => {
    expect(
      toQuestionAnswerWriteBody({
        'question-1': [' The mission matters. '],
        'question-2': ['Morning', 'Evening'],
        empty: [''],
      }),
    ).toEqual([
      { questionId: 'question-1', values: ['The mission matters.'] },
      { questionId: 'question-2', values: ['Morning', 'Evening'] },
    ]);
  });
});
