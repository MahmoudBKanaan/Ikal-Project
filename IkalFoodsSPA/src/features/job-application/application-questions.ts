import type { PublicJobQuestionResponse } from '@shared/api/generated/types.gen';

export type ApplicationQuestion = Readonly<{
  id: string;
  prompt: string;
  responseType: 'SHORT_TEXT' | 'LONG_TEXT' | 'SINGLE_CHOICE' | 'MULTIPLE_CHOICE' | 'BOOLEAN';
  required: boolean;
  options: readonly string[];
  sortOrder: number;
}>;

export type ApplicationQuestionAnswers = Readonly<Record<string, readonly string[]>>;

export type ApplicationQuestionAnswerWrite = {
  questionId: string;
  values: string[];
};

const RESPONSE_TYPES = new Set<ApplicationQuestion['responseType']>([
  'SHORT_TEXT',
  'LONG_TEXT',
  'SINGLE_CHOICE',
  'MULTIPLE_CHOICE',
  'BOOLEAN',
]);

export function normalizeApplicationQuestions(
  questions: readonly PublicJobQuestionResponse[] | undefined,
): readonly ApplicationQuestion[] {
  return (questions ?? [])
    .flatMap((question): ApplicationQuestion[] => {
      const id = question.id?.trim();
      const prompt = question.prompt?.trim();
      const responseType = question.responseType;
      if (!id || !prompt || !responseType || !RESPONSE_TYPES.has(responseType)) return [];
      const options = (question.options ?? []).map((option) => option.trim()).filter(Boolean);
      if (
        (responseType === 'SINGLE_CHOICE' || responseType === 'MULTIPLE_CHOICE') &&
        options.length < 2
      ) {
        return [];
      }
      return [
        Object.freeze({
          id,
          prompt,
          responseType,
          required: question.required === true,
          options: Object.freeze(options),
          sortOrder: question.sortOrder ?? 0,
        }),
      ];
    })
    .sort((left, right) => left.sortOrder - right.sortOrder || left.id.localeCompare(right.id));
}

export function isQuestionAnswered(
  question: ApplicationQuestion,
  answers: ApplicationQuestionAnswers,
): boolean {
  const values = answers[question.id] ?? [];
  if (values.length === 0 || values.some((value) => !value.trim())) return false;
  if (question.responseType === 'BOOLEAN') {
    return values.length === 1 && (values[0] === 'true' || values[0] === 'false');
  }
  if (question.responseType === 'SINGLE_CHOICE') {
    return values.length === 1 && question.options.includes(values[0] ?? '');
  }
  if (question.responseType === 'MULTIPLE_CHOICE') {
    return (
      new Set(values).size === values.length &&
      values.every((value) => question.options.includes(value))
    );
  }
  return values.length === 1;
}

export function missingRequiredQuestionIds(
  questions: readonly ApplicationQuestion[],
  answers: ApplicationQuestionAnswers,
): readonly string[] {
  return questions
    .filter((question) => question.required && !isQuestionAnswered(question, answers))
    .map((question) => question.id);
}

export function toQuestionAnswerWriteBody(
  answers: ApplicationQuestionAnswers,
): ApplicationQuestionAnswerWrite[] {
  return Object.entries(answers).flatMap(([questionId, values]) => {
    const normalized = values.map((value) => value.trim()).filter(Boolean);
    return normalized.length > 0 ? [{ questionId, values: normalized }] : [];
  });
}
