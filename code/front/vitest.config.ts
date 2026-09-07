import { realpathSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

import { defineConfig } from 'vitest/config';

const projectRoot = realpathSync.native(fileURLToPath(new URL('.', import.meta.url)));

export default defineConfig({
  // Keep a single module identity on case-insensitive filesystems. Without a
  // canonical root, Windows can load the same file through `documents` and
  // `Documents`, which creates duplicate Error constructors and breaks
  // instanceof checks nondeterministically.
  root: projectRoot,
});
