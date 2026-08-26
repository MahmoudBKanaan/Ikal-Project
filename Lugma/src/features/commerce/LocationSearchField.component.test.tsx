import { beforeEach, describe, expect, it, jest } from '@jest/globals';
import { fireEvent, render } from '@testing-library/react-native';
import { LocationSearchField } from './LocationSearchField';

const city = {
  id: 'abha-city',
  name: 'أبها',
  nameAr: 'أبها',
  nameEn: 'Abha',
};

describe('LocationSearchField', () => {
  const onQueryChange = jest.fn();
  const onSelect = jest.fn();

  beforeEach(() => {
    onQueryChange.mockClear();
    onSelect.mockClear();
  });

  it('keeps typed Arabic text as a filter and requires selecting a result', () => {
    const screen = render(
      <LocationSearchField
        testID="address-city"
        label="المدينة"
        query="اب"
        results={[city]}
        emptyLabel="لا توجد مدن مطابقة"
        locale="ar"
        rtl
        onQueryChange={onQueryChange}
        onSelect={onSelect}
      />,
    );

    expect(screen.getByDisplayValue('اب')).toBeTruthy();
    expect(screen.getByText('أبها')).toBeTruthy();
    fireEvent.press(screen.getByTestId('address-city-option-abha-city'));
    expect(onSelect).toHaveBeenCalledWith(city);
  });

  it('disables neighborhood search until a city is selected', () => {
    const screen = render(
      <LocationSearchField
        testID="address-district"
        label="Neighborhood"
        query="Center"
        results={[{ id: 'n1', name: 'City Center' }]}
        emptyLabel="No matching neighborhoods"
        disabled
        locale="en"
        rtl={false}
        onQueryChange={onQueryChange}
        onSelect={onSelect}
      />,
    );

    expect(screen.getByTestId('address-district-input').props.editable).toBe(
      false,
    );
    expect(screen.queryByTestId('address-district-option-n1')).toBeNull();
  });

  it('shows English results in LTR and retry on error', () => {
    const onRetry = jest.fn();
    const screen = render(
      <LocationSearchField
        testID="address-city"
        label="City"
        query="Abh"
        results={[{ id: 'abha-city', name: 'Abha' }]}
        emptyLabel="No matching cities"
        error="unavailable"
        locale="en"
        rtl={false}
        onQueryChange={onQueryChange}
        onSelect={onSelect}
        onRetry={onRetry}
      />,
    );

    fireEvent.press(screen.getByTestId('address-city-retry'));
    expect(onRetry).toHaveBeenCalledTimes(1);
    expect(JSON.stringify(screen.getByTestId('address-city-input').props.style))
      .toContain('ltr');
  });

  it('shows English names without changing the stored city id', () => {
    const screen = render(
      <LocationSearchField
        testID="address-city"
        label="City"
        query=""
        selected={city}
        results={[city]}
        emptyLabel="No matching cities"
        locale="en"
        rtl={false}
        onQueryChange={onQueryChange}
        onSelect={onSelect}
      />,
    );

    expect(screen.getByDisplayValue('Abha')).toBeTruthy();
    expect(screen.getByTestId('address-city-selected').props.children).toBe(
      'Abha',
    );
    expect(screen.queryByTestId('address-city-option-abha-city')).toBeNull();
  });

  it('does not display background reload state beneath a selected value', () => {
    const screen = render(
      <LocationSearchField
        testID="address-city"
        label="City"
        query=""
        selected={city}
        results={[]}
        loading
        error="unavailable"
        emptyLabel="No matching cities"
        locale="en"
        rtl={false}
        onQueryChange={onQueryChange}
        onSelect={onSelect}
        onRetry={jest.fn()}
      />,
    );

    expect(screen.queryByTestId('address-city-loading')).toBeNull();
    expect(screen.queryByTestId('address-city-retry')).toBeNull();
    expect(screen.getByTestId('address-city-selected')).toBeTruthy();
  });

  it('distinguishes a valid empty catalogue from a failed request', () => {
    const empty = render(
      <LocationSearchField
        testID="address-city"
        label="City"
        query="xyz"
        results={[]}
        emptyLabel="No matching cities"
        locale="en"
        rtl={false}
        onQueryChange={onQueryChange}
        onSelect={onSelect}
      />,
    );
    expect(empty.getByTestId('address-city-empty')).toBeTruthy();

    const failed = render(
      <LocationSearchField
        testID="address-city"
        label="City"
        query="xyz"
        results={[]}
        emptyLabel="No matching cities"
        error="unavailable"
        locale="en"
        rtl={false}
        onQueryChange={onQueryChange}
        onSelect={onSelect}
        onRetry={jest.fn()}
      />,
    );
    expect(failed.queryByTestId('address-city-empty')).toBeNull();
    expect(failed.getByTestId('address-city-retry')).toBeTruthy();
  });
});
