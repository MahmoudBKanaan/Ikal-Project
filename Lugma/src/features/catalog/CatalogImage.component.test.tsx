import { describe, expect, it } from '@jest/globals';
import { act, render } from '@testing-library/react-native';
import { CatalogImage } from './CatalogImage';
import { catalogImageCacheKey, menuItemImageUri } from './catalog-api';

describe('CatalogImage', () => {
  it('binds cache and recycle identity to the item and requested size', () => {
    const first = {
      id: 'item-a',
      imageFileId: '/catalog/v1/luqma/images/01.webp',
    };
    const second = {
      id: 'item-b',
      imageFileId: '/catalog/v1/luqma/images/02.webp',
    };
    const screen = render(
      <>
        <CatalogImage item={first} fallbackIndex={0} style={{}} testID="one" />
        <CatalogImage item={second} fallbackIndex={0} style={{}} testID="two" />
      </>,
    );
    const firstUri = menuItemImageUri(first, 640);
    const secondUri = menuItemImageUri(second, 640);
    const firstKey = catalogImageCacheKey(first.id, 640, firstUri);
    const secondKey = catalogImageCacheKey(second.id, 640, secondUri);

    expect(screen.getByTestId('one').props).toMatchObject({
      recyclingKey: firstKey,
      cachePolicy: 'memory-disk',
      transition: 0,
      source: { uri: firstUri, cacheKey: firstKey },
    });
    expect(screen.getByTestId('two').props).toMatchObject({
      recyclingKey: secondKey,
      source: { uri: secondUri, cacheKey: secondKey },
    });
    expect(firstKey).not.toBe(secondKey);
    expect(screen.getByTestId('one').props.placeholder).toBeUndefined();
  });

  it('does not keep a recycled list index inside the cache key', () => {
    const item = {
      id: 'item-a',
      imageFileId: '/catalog/v1/luqma/images/01.webp',
    };
    const first = render(
      <CatalogImage item={item} fallbackIndex={0} style={{}} testID="image" />,
    );
    const firstKey = first.getByTestId('image').props.recyclingKey;
    first.rerender(
      <CatalogImage item={item} fallbackIndex={9} style={{}} testID="image" />,
    );
    expect(first.getByTestId('image').props.recyclingKey).toBe(firstKey);
  });

  it('uses the 320px thumbnail for compact Home cards', () => {
    const item = {
      id: 'item-a',
      imageFileId: '/catalog/v1/luqma/images/01.webp',
    };
    const screen = render(
      <CatalogImage item={item} compact style={{}} testID="image" />,
    );

    expect(screen.getByTestId('image').props.source.uri).toContain(
      '/thumbs/320/01.webp',
    );
    expect(screen.getByTestId('image').props.recyclingKey).toContain(':320:');
  });

  it('renders a newly uploaded versioned image across catalog cards', () => {
    const item = {
      id: 'item-a',
      imageFileId: '067b3f51-947c-4c48-8e83-4c9ccfc0893c',
      imageUrl:
        '/api/v1/public/menu-items/item-a/image?v=067b3f51-947c-4c48-8e83-4c9ccfc0893c',
    };
    const screen = render(
      <CatalogImage item={item} compact style={{}} testID="image" />,
    );

    expect(screen.getByTestId('image').props.source.uri).toBe(
      'http://127.0.0.1:8080/api/v1/public/menu-items/item-a/image?v=067b3f51-947c-4c48-8e83-4c9ccfc0893c',
    );
    expect(screen.getByTestId('image').props.recyclingKey).toContain(
      '067b3f51-947c-4c48-8e83-4c9ccfc0893c',
    );
  });

  it('falls back to the local catalog image when the remote file fails', () => {
    const screen = render(
      <CatalogImage
        item={{
          id: 'item-a',
          imageFileId: '/catalog/v1/luqma/images/01.webp',
        }}
        style={{}}
        testID="image"
      />,
    );
    const remote = screen.getByTestId('image').props.source;
    expect(remote.uri).toContain('/01.webp');
    act(() => {
      screen.getByTestId('image').props.onError();
    });
    expect(screen.getByTestId('image').props.source.uri).toBeUndefined();
    expect(screen.getByTestId('image').props.source).not.toEqual(remote);
  });
});
