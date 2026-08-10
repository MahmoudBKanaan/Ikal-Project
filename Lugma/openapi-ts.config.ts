import { defineConfig } from '@hey-api/openapi-ts';

export default defineConfig({
  input: '../IkalFoodsSPA/contracts/openapi/ikal-public-api-v1.json',
  output: { clean: true, path: 'src/shared/api/generated' },
  plugins: ['@hey-api/client-fetch', '@hey-api/typescript', '@hey-api/sdk'],
});
