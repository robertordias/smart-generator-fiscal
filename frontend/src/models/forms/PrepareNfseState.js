export const ns = 'http://www.sped.fazenda.gov.br/nfse';
export const escape = value => String(value).replace(/[&<>"']/g, c => ({
  '&': '&amp;',
  '<': '&lt;',
  '>': '&gt;',
  '"': '&quot;',
  "'": '&apos;'
})[c]);
export const tag = (name, value) => `<${name}>${escape(value)}</${name}>`;
