import { classNames } from '@shared/ui/class-names';
import { SafeHtml } from '@shared/ui/content/SafeHtml';
import { Icon } from '@shared/ui/Icon/Icon';
import { useId, useState } from 'react';

export type FAQItem = Readonly<{
  id: string;
  question: string;
  answerHtml: string;
  category?: string;
}>;

export type FAQAccordionProps = {
  className?: string;
  items: readonly FAQItem[];
  /** Controlled expanded ids; when omitted the component is uncontrolled multi-open. */
  expandedIds?: readonly string[];
  onExpandedChange?: (ids: readonly string[]) => void;
  allowMultiple?: boolean;
};

/**
 * Semantic FAQ disclosures with mirrored chevrons and crawlable answers (M-019).
 */
export function FAQAccordion({
  allowMultiple = true,
  className,
  expandedIds,
  items,
  onExpandedChange,
}: FAQAccordionProps) {
  const baseId = useId();
  const [internalExpanded, setInternalExpanded] = useState<readonly string[]>([]);
  const expanded = expandedIds ?? internalExpanded;

  const setExpanded = (next: readonly string[]) => {
    if (expandedIds === undefined) setInternalExpanded(next);
    onExpandedChange?.(next);
  };

  const toggle = (id: string) => {
    if (expanded.includes(id)) {
      setExpanded(expanded.filter((value) => value !== id));
      return;
    }
    setExpanded(allowMultiple ? [...expanded, id] : [id]);
  };

  return (
    <div className={classNames('faq-accordion', className)}>
      {items.map((item) => {
        const isOpen = expanded.includes(item.id);
        const panelId = `${baseId}-panel-${item.id}`;
        const buttonId = `${baseId}-button-${item.id}`;
        return (
          <div
            className={classNames('faq-accordion__item', isOpen && 'faq-accordion__item--open')}
            data-expanded={isOpen ? true : undefined}
            id={item.id}
            key={item.id}
          >
            <h3 className="faq-accordion__heading">
              <button
                aria-controls={panelId}
                aria-expanded={isOpen}
                className="faq-accordion__trigger m3-state-layer"
                id={buttonId}
                onClick={() => {
                  toggle(item.id);
                }}
                type="button"
              >
                <span className="faq-accordion__question type-title-small">{item.question}</span>
                <Icon className="faq-accordion__chevron" decorative name="chevron" />
              </button>
            </h3>
            <div
              aria-labelledby={buttonId}
              className="faq-accordion__panel"
              hidden={!isOpen}
              id={panelId}
              role="region"
            >
              <SafeHtml className="faq-accordion__answer" html={item.answerHtml} />
            </div>
          </div>
        );
      })}
    </div>
  );
}
