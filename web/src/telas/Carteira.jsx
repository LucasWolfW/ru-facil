import { useEffect, useState } from 'react'
import { api, reais } from '../api'

// Funcionalidade 3: recarga Pix (RN04, RN05) e extrato.
export default function Carteira({ usuario, recarregarUsuario }) {
  const [valor, setValor] = useState(String((usuario.precoRefeicaoCentavos || 260) * 10 / 100).replace('.', ','))
  const [cobranca, setCobranca] = useState(null)
  const [extrato, setExtrato] = useState([])
  const [msg, setMsg] = useState(null)

  const carregarExtrato = () => api('/carteira/extrato').then(setExtrato)
  useEffect(() => { carregarExtrato() }, [])

  async function gerar() {
    setMsg(null)
    const centavos = Math.round(parseFloat(valor.replace(',', '.')) * 100)
    try {
      setCobranca(await api('/carteira/recargas', { metodo: 'POST', corpo: { valorCentavos: centavos } }))
    } catch (e) {
      setMsg({ tipo: 'erro', texto: e.message })
    }
  }

  async function simularPagamento() {
    try {
      await api(`/carteira/recargas/${cobranca.id}/simular-pagamento`, { metodo: 'POST' })
      setMsg({ tipo: 'ok', texto: `Pagamento confirmado: ${reais(cobranca.valorCentavos)} adicionados ao saldo.` })
      setCobranca(null)
      recarregarUsuario()
      carregarExtrato()
    } catch (e) {
      setMsg({ tipo: 'erro', texto: e.message })
    }
  }

  const sinal = { RECARGA: '+', DESBLOQUEIO: '+', BLOQUEIO: '−', DEBITO: '−' }

  return (
    <>
      <div className="card">
        <div className="suave">Saldo disponível</div>
        <div className="saldo">{reais(usuario.saldoCentavos)}</div>
        {usuario.bloqueadoCentavos > 0 && <div className="suave">{reais(usuario.bloqueadoCentavos)} bloqueado em reservas</div>}
      </div>
      {msg && <div className={`aviso ${msg.tipo}`}>{msg.texto}</div>}
      <div className="card">
        <h2>Recarga Pix</h2>
        {!cobranca ? (
          <>
            <label>Valor (R$)</label>
            <input inputMode="decimal" value={valor} onChange={(e) => setValor(e.target.value)} />
            <div className="suave" style={{ marginTop: 6 }}>Mínimo: uma refeição ({reais(Math.max(usuario.precoRefeicaoCentavos, 100))}). Créditos não expiram.</div>
            <button className="btn" onClick={gerar}>Gerar Pix</button>
          </>
        ) : (
          <>
            <div className="suave">Valor: <strong>{reais(cobranca.valorCentavos)}</strong> · expira às {new Date(cobranca.expiraEm).toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })}</div>
            <label>Pix copia e cola</label>
            <code className="cc">{cobranca.copiaECola}</code>
            <div className="aviso ok" style={{ marginTop: 10 }}>Aguardando pagamento… O saldo entra quando o banco confirmar.</div>
            <button className="btn" onClick={simularPagamento}>Simular pagamento (demonstração)</button>
            <button className="btn sec" onClick={() => setCobranca(null)}>Cancelar</button>
          </>
        )}
      </div>
      <div className="card">
        <h2>Extrato</h2>
        {extrato.length === 0 && <div className="suave">Sem movimentações.</div>}
        <div className="lista-extrato">
          {extrato.map((m, i) => (
            <div key={i}>
              <span>{m.descricao}<br /><span className="suave">{new Date(m.criadoEm).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })}</span></span>
              <span className={sinal[m.tipo] === '+' ? 'mais' : 'menos'}>{sinal[m.tipo]} {reais(m.valorCentavos)}</span>
            </div>
          ))}
        </div>
      </div>
    </>
  )
}
