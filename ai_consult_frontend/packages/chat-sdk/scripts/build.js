const fs = require('fs');
const path = require('path');

const srcDir = path.join(__dirname, '..', 'src');
const distDir = path.join(__dirname, '..', 'dist');

if (!fs.existsSync(distDir)) {
  fs.mkdirSync(distDir, { recursive: true });
}

const jsContent = fs.readFileSync(path.join(srcDir, 'chat-sdk.js'), 'utf8');
const cssContent = fs.readFileSync(path.join(srcDir, 'styles', 'chat-sdk.css'), 'utf8');

const umdWrapper = `(function (global, factory) {
  typeof exports === 'object' && typeof module !== 'undefined' ? module.exports = factory() :
  typeof define === 'function' && define.amd ? define(factory) :
  (global = typeof globalThis !== 'undefined' ? globalThis : global || self, global.AIChatSDK = factory());
}(this, (function () {
  'use strict';
  var exports = {};
  ${jsContent.replace(/global\.AIChatSDK = AIChatSDK;/g, 'return AIChatSDK;').replace(/\(function\(global\)/, '').replace(/\}\)\(typeof window/, '').replace(/\?\s*window\s*:\s*this\);?$/, '')}
})));`;

const esmContent = jsContent.replace(/\(function\(global\)/, '').replace(/\}\)\(typeof window/, '').replace(/\?\s*window\s*:\s*this\);?$/, '').replace(/if \(typeof module !== 'undefined' && module\.exports\)/, 'export default AIChatSDK; if (false)').replace(/module\.exports = AIChatSDK;/, '');

fs.writeFileSync(path.join(distDir, 'chat-sdk.js'), umdWrapper);
fs.writeFileSync(path.join(distDir, 'chat-sdk.esm.js'), esmContent);
fs.writeFileSync(path.join(distDir, 'chat-sdk.css'), cssContent);

console.log('Build completed!');
console.log('- dist/chat-sdk.js (UMD)');
console.log('- dist/chat-sdk.esm.js (ESM)');
console.log('- dist/chat-sdk.css');
