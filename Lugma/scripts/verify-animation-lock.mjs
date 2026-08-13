import { createHash } from 'node:crypto';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const projectRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const animationPath = path.join(projectRoot, 'src', 'features', 'entry', 'SaudiBurgerChase.tsx');
const expectedHash = '7d993c6afb2d415eb8de33db6b6f676f4cdb5529452150a6f3649cd2abe782be';
const actualHash = createHash('sha256').update(await readFile(animationPath)).digest('hex');

if (actualHash !== expectedHash) {
  console.error('The locked Saudi/burger animation source has changed.');
  console.error(`Expected: ${expectedHash}`);
  console.error(`Actual:   ${actualHash}`);
  console.error('Review the visual change explicitly before updating the animation lock.');
  process.exit(1);
}

console.log('Saudi/burger animation lock verified.');
