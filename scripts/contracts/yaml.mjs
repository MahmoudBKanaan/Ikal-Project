/** Restricted YAML 1.1 loader/dumper for contracts/traceability.yaml. */

export function parseYaml(text) {
  const lines = text.replace(/^\uFEFF/, "").split(/\r?\n/);
  const root = {};
  const stack = [{ indent: -1, value: root, kind: "map" }];

  const parseScalar = (raw) => {
    const value = raw.trim();
    if (value === "" || value === "null" || value === "~") return null;
    if (value === "[]") return [];
    if (value === "{}") return {};
    if (value === "true") return true;
    if (value === "false") return false;
    if (/^-?\d+$/.test(value)) return Number(value);
    if (
      (value.startsWith('"') && value.endsWith('"')) ||
      (value.startsWith("'") && value.endsWith("'"))
    ) {
      return value.slice(1, -1);
    }
    const comment = value.indexOf(" #");
    return comment >= 0 ? value.slice(0, comment).trim() : value;
  };

  for (let i = 0; i < lines.length; i += 1) {
    const raw = lines[i];
    if (!raw.trim() || raw.trim().startsWith("#")) continue;
    const indent = raw.match(/^ */u)[0].length;
    const trimmed = raw.trim();
    while (stack.length > 1 && indent <= stack[stack.length - 1].indent) {
      stack.pop();
    }
    const parent = stack[stack.length - 1];

    if (trimmed.startsWith("- ")) {
      const rest = trimmed.slice(2);
      if (!Array.isArray(parent.value)) {
        throw new Error(`YAML list item without list parent at line ${i + 1}`);
      }
      if (rest.includes(": ") || rest.endsWith(":")) {
        const item = {};
        parent.value.push(item);
        stack.push({ indent, value: item, kind: "map" });
        const colon = rest.indexOf(":");
        const key = rest.slice(0, colon).trim();
        const after = rest.slice(colon + 1).trim();
        if (after === "" || after === "|" || after === ">") {
          const next = peekKind(lines, i + 1, indent);
          item[key] = next === "list" ? [] : {};
          stack.push({
            indent: indent + 2,
            value: item[key],
            kind: next === "list" ? "list" : "map",
          });
        } else {
          item[key] = parseScalar(after);
        }
      } else {
        parent.value.push(parseScalar(rest));
      }
      continue;
    }

    const colon = trimmed.indexOf(":");
    if (colon < 0) throw new Error(`YAML expected key at line ${i + 1}`);
    const key = trimmed.slice(0, colon).trim();
    const after = trimmed.slice(colon + 1).trim();
    if (parent.kind !== "map") {
      throw new Error(`YAML map entry under list at line ${i + 1}`);
    }
    if (after === "" || after === "|" || after === ">") {
      const next = peekKind(lines, i + 1, indent);
      const child = next === "list" ? [] : {};
      parent.value[key] = child;
      stack.push({ indent, value: child, kind: next === "list" ? "list" : "map" });
    } else {
      parent.value[key] = parseScalar(after);
    }
  }
  return root;
}

function peekKind(lines, start, parentIndent) {
  for (let i = start; i < lines.length; i += 1) {
    const raw = lines[i];
    if (!raw.trim() || raw.trim().startsWith("#")) continue;
    const indent = raw.match(/^ */u)[0].length;
    if (indent <= parentIndent) return "map";
    return raw.trim().startsWith("- ") ? "list" : "map";
  }
  return "map";
}

export function dumpYaml(value, indent = 0) {
  const pad = "  ".repeat(indent);
  if (Array.isArray(value)) {
    if (value.length === 0) return `${pad}[]\n`;
    return value
      .map((item) => {
        if (item !== null && typeof item === "object" && !Array.isArray(item)) {
          const keys = Object.keys(item);
          if (keys.length === 0) return `${pad}-\n`;
          const [first, ...rest] = keys;
          const firstVal = item[first];
          let block = `${pad}- ${dumpKeyValue(first, firstVal, indent + 1, true)}`;
          for (const key of rest) {
            block += dumpKeyValue(key, item[key], indent + 1, false);
          }
          return block;
        }
        return `${pad}- ${formatScalar(item)}\n`;
      })
      .join("");
  }
  if (value !== null && typeof value === "object") {
    return Object.entries(value)
      .map(([key, child]) => dumpKeyValue(key, child, indent, false))
      .join("");
  }
  return `${pad}${formatScalar(value)}\n`;
}

function dumpKeyValue(key, child, indent, inlineListFirst) {
  const pad = inlineListFirst ? "" : "  ".repeat(indent);
  const prefix = inlineListFirst ? "" : pad;
  if (child !== null && typeof child === "object") {
    const empty = Array.isArray(child) ? child.length === 0 : Object.keys(child).length === 0;
    if (empty) {
      return `${prefix}${key}: ${Array.isArray(child) ? "[]" : "{}"}\n`;
    }
    return `${prefix}${key}:\n${dumpYaml(child, indent + (inlineListFirst ? 1 : 1))}`.replace(
      /^\n/,
      "",
    );
  }
  return `${prefix}${key}: ${formatScalar(child)}\n`;
}

function formatScalar(value) {
  if (value === null || value === undefined) return "null";
  if (typeof value === "boolean" || typeof value === "number") return String(value);
  const text = String(value);
  if (text === "" || /[:#{}[\],&*?]|^\s|\s$/.test(text)) {
    return JSON.stringify(text);
  }
  return text;
}
