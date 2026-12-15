const fs = require('fs');
const path = require('path');

const resDir = path.join(__dirname, 'app', 'src', 'main', 'res');

function parseStringsXml(filePath) {
  const xml = fs.readFileSync(filePath, 'utf8');
  const map = new Map();
  const re = /<string\s+name="([^"]+)">([\s\S]*?)<\/string>/g;
  let m;
  while ((m = re.exec(xml)) !== null) {
    map.set(m[1], m[2].trim());
  }
  return map;
}

function auditI18nParity() {
  const en = parseStringsXml(path.join(resDir, 'values', 'strings.xml'));
  const es = parseStringsXml(path.join(resDir, 'values-es', 'strings.xml'));
  const missingInEs = [];
  const extraInEs = [];
  const emptyStrings = [];

  for (const [k, v] of en.entries()) {
    if (!v) emptyStrings.push(`en:${k}`);
    if (!es.has(k)) missingInEs.push(k);
  }
  for (const [k, v] of es.entries()) {
    if (!v) emptyStrings.push(`es:${k}`);
    if (!en.has(k)) extraInEs.push(k);
  }

  return { enCount: en.size, esCount: es.size, missingInEs, extraInEs, emptyStrings };
}

function auditXmlVirtualDom(folderName) {
  const dir = path.join(resDir, folderName);
  const files = fs.readdirSync(dir).filter(f => f.endsWith('.xml'));
  const hardcoded = [];
  const treeSummary = [];

  for (const file of files) {
    const content = fs.readFileSync(path.join(dir, file), 'utf8');
    const attrRe = /(android:text|android:hint|app:placeholderText|app:title|android:title)="([^"]+)"/g;
    let m;
    while ((m = attrRe.exec(content)) !== null) {
      const val = m[2];
      if (!val.startsWith('@string/') && !/^\d+$/.test(val)) {
        hardcoded.push(`${folderName}/${file}: ${m[1]}="${val}"`);
      }
    }
    const idCount = (content.match(/android:id="@\+id\//g) || []).length;
    treeSummary.push({ file: `${folderName}/${file}`, ids: idCount });
  }
  return { hardcoded, treeSummary };
}

function auditIconDrawables() {
  const catalogPath = path.join(__dirname, 'app', 'src', 'main', 'java', 'com', 'nitsutech', 'sincewhen', 'util', 'IconCatalog.java');
  const content = fs.readFileSync(catalogPath, 'utf8');
  const re = /R\.drawable\.(ic_task_[a-z0-9_]+)/g;
  const missing = [];
  let count = 0;
  let m;
  while ((m = re.exec(content)) !== null) {
    count++;
    const drawableFile = path.join(resDir, 'drawable', `${m[1]}.xml`);
    if (!fs.existsSync(drawableFile)) {
      missing.push(m[1]);
    }
  }
  return { count, missing };
}

const i18n = auditI18nParity();
const layouts = auditXmlVirtualDom('layout');
const menus = auditXmlVirtualDom('menu');
const icons = auditIconDrawables();

console.log('=== SinceWhen UI & i18n Audit ===');
console.log(`Strings EN: ${i18n.enCount}, ES: ${i18n.esCount}`);
console.log(`Icons referenced in IconCatalog: ${icons.count}`);
console.log('Virtual DOM component counts:', [...layouts.treeSummary, ...menus.treeSummary]);

let failed = false;
if (i18n.missingInEs.length || i18n.extraInEs.length || i18n.emptyStrings.length) {
  console.error('i18n parity error:', i18n);
  failed = true;
}
if (layouts.hardcoded.length || menus.hardcoded.length) {
  console.error('Hardcoded UI strings found:', [...layouts.hardcoded, ...menus.hardcoded]);
  failed = true;
}
if (icons.missing.length) {
  console.error('Missing icon drawables:', icons.missing);
  failed = true;
}

if (failed) {
  process.exit(1);
}
console.log('PASS: 100% i18n parity, zero hardcoded strings, all drawables present.');
