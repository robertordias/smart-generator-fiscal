export function Brand({
  light = false
}) {
  return <div className={`brand ${light ? 'brand-light' : ''}`}><div className="brand-symbol"><span /><span /><span /></div><div><div className="brand-title">SA<span> Trindade</span></div><div className="brand-subtitle">GESTÃO PARA CONTABILIDADES</div></div></div>;
}
