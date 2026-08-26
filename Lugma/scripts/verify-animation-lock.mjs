import { createHash } from 'node:crypto';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const projectRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const animationPath = path.join(projectRoot, 'src', 'features', 'entry', 'SaudiBurgerChase.tsx');
const expectedHash = '87555afda761d590c23a4f15ba6b006271e8e16c9e634827eda650012e45da95';
const actualHash = createHash('sha256').update(await readFile(animationPath)).digest('hex');

if (actualHash !== expectedHash) {
  console.error('The locked Saudi/burger animation source has changed.');
  console.error(`Expected: ${expectedHash}`);
  console.error(`Actual:   ${actualHash}`);
  console.error('Review the visual change explicitly before updating the animation lock.');
  process.exit(1);
}

console.log('Saudi/burger animation lock verified.');
