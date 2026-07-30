import type { Meta, StoryObj } from "@storybook/react-vite";

import { App } from "./App";

const meta = {
  title: "Foundation/Application",
  component: App,
  parameters: {
    docs: {
      description: {
        component:
          "Neutral IFM foundation. Shared design-system stories will be added after P0D-001 is approved.",
      },
    },
  },
} satisfies Meta<typeof App>;

export default meta;
type Story = StoryObj<typeof meta>;

export const Desktop: Story = {};

export const Mobile: Story = {
  globals: {
    viewport: { value: "mobile1", isRotated: false },
  },
};
