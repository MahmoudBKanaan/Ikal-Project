import { describe, expect, it, vi } from 'vitest';
import {
  definitionForCategory,
  orderedCatalogCategories,
} from './category-config';

vi.mock('@/shared/config/runtime', () => ({
  runtime: { apiUrl: 'http://127.0.0.1:8080' },
}));

describe('shared catalog categories', () => {
  it('shows every top-level backend category in backend sort order', () => {
    const categories = [
      { id: 'desserts', nameEn: 'Desserts', sortOrder: 3 },
      { id: 'seasonal', nameEn: 'Seasonal', sortOrder: 0 },
      { id: 'drinks', nameEn: 'Drinks', sortOrder: 2 },
      {
        id: 'child',
        parentCategoryId: 'seasonal',
        nameEn: 'Child',
        sortOrder: 0,
      },
      { id: 'salads', nameEn: 'Salads', sortOrder: 1 },
    ];
    expect(
      orderedCatalogCategories(categories).map(({ category }) => category.id),
    ).toEqual(['seasonal', 'salads', 'drinks', 'desserts']);
  });

  it('renders live bilingual names and resolves the uploaded WebP URL', () => {
    const definition = definitionForCategory({
      id: 'new-category',
      nameAr: 'الموسمية',
      nameEn: 'Seasonal',
      iconUrl: '/api/v1/public/menu-categories/new-category/icon?v=file-id',
    });
    expect(definition).toMatchObject({
      key: 'new-category',
      ar: 'الموسمية',
      en: 'Seasonal',
    });
    expect(definition.iconUrl).toMatch(
      /\/api\/v1\/public\/menu-categories\/new-category\/icon\?v=file-id$/,
    );
  });
});
