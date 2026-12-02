import { useCallback, useEffect, useState } from 'react'
import { api, dataBR, hojeISO, reais } from '../api'

// Funcionalidades 2 e 4: cardápio da semana + reservar/cancelar (RN06–RN09, RN12, RN14).
export default function Cardapio({ usuario, recarregarUsuario }) {
  const [semana, setSemana] = useState(0)
  const [refeicoes, setRefeicoes] = useState([])
  const [reservas, setReservas] = useState([])
  const [escolhendo, setEscolhendo] = useState(null)
  const [opcao, setOpcao] = useState('PRINCIPAL')
  const [msg, setMsg] = useState(null)

  const carregar = useCallback(async () => {
    const base = new Date()
    base.setDate(base.getDate() + semana * 7)
    const iso = `${base.getFullYear()}-${String(base.getMonth() + 1).padStart(2, '0')}-${String(base.getDate()).padStart(2, '0')}`
    setRefeicoes(await api(`/cardapio?data=${iso}`))
    setReservas(await api('/reservas'))
  }, [semana])

  useEffect(() => { carregar() }, [carregar])

  const reservaDe = (id) => reservas.find((r) => r.refeicaoId === id && r.status !== 'CANCELADA')
  const encerrada = (r) => {
    const agora = new Date()
    const [h, m] = r.limiteReserva.split(':')
    const [a, mes, d] = r.data.split('-')
    return agora > new Date(+a, +mes - 1, +d, +h, +m)
  }

  async function confirmar() {
    try {
      await api('/reservas', { metodo: 'POST', corpo: { refeicaoId: escolhendo.id, opcao } })
      setMsg({ tipo: 'ok', texto: `Reserva confirmada! ${reais(usuario.precoRefeicaoCentavos)} ficam bloqueados até a passagem.` })
      setEscolhendo(null)
      await carregar()
      recarregarUsuario()
    } catch (e) {
      setMsg({ tipo: 'erro', texto: e.message })
    }
  }

  async function cancelar(reserva) {
    try {
      await api(`/reservas/${reserva.id}`, { metodo: 'DELETE' })
      setMsg({ tipo: 'ok', texto: 'Reserva cancelada. O valor voltou para o saldo.' })
      await carregar()
      recarregarUsuario()
    } catch (e) {
      setMsg({ tipo: 'erro', texto: e.message })
    }
  }

  return (
    <>
      <div className="linha" style={{ marginBottom: 12 }}>
        <button className="btn sec pequeno" disabled={semana === 0} onClick={() => setSemana(semana - 1)}>← Anterior</button>
        <strong>{semana === 0 ? 'Esta semana' : 'Próxima semana'}</strong>
        <button className="btn sec pequeno" disabled={semana === 1} onClick={() => setSemana(semana + 1)}>Próxima →</button>
      </div>
      {msg && <div className={`aviso ${msg.tipo}`}>{msg.texto}</div>}
      {refeicoes.length === 0 && <div className="card suave">Cardápio ainda não publicado.</div>}
      {refeicoes.map((r) => {
        const res = reservaDe(r.id)
        const fechada = encerrada(r)
        const lotada = r.reservadas >= r.capacidade
        return (
          <div className="card" key={r.id} style={r.data === hojeISO() ? { borderColor: 'var(--verde-2)' } : null}>
            <div className="linha">
              <h3>{dataBR(r.data)} · {r.tipo === 'ALMOCO' ? 'Almoço' : 'Jantar'}</h3>
              {res ? <span className="etiqueta">{res.status === 'CONSUMIDA' ? 'Consumida' : 'Reservado'}</span>
                : fechada ? <span className="etiqueta cinza">Encerrada</span>
                  : lotada ? <span className="etiqueta vermelha">Lotado</span> : null}
            </div>
            <div>{r.principal} · {r.acompanhamentos}</div>
            <div className="suave">🌱 {r.vegetariano} {r.alergenicos ? `· contém ${r.alergenicos.toLowerCase()}` : ''}</div>
            <div className="suave">Reserva até {r.limiteReserva} · {r.reservadas}/{r.capacidade} vagas</div>
            {escolhendo?.id === r.id ? (
              <>
                <div className="opcoes">
                  {[['PRINCIPAL', r.principal], ['VEGETARIANA', r.vegetariano]].map(([v, nome]) => (
                    <label key={v} className={`opcao ${opcao === v ? 'marcada' : ''}`}>
                      <input type="radio" name="opcao" checked={opcao === v} onChange={() => setOpcao(v)} />
                      {v === 'PRINCIPAL' ? 'Prato principal' : 'Opção vegetariana'}: {nome}
                    </label>
                  ))}
                </div>
                <div className="suave" style={{ marginTop: 8 }}>Valor: {reais(usuario.precoRefeicaoCentavos)} (bloqueado no saldo)</div>
                <button className="btn" onClick={confirmar}>Confirmar reserva</button>
                <button className="btn sec" onClick={() => setEscolhendo(null)}>Voltar</button>
              </>
            ) : res && res.status === 'ATIVA' && !fechada ? (
              <button className="btn perigo" onClick={() => cancelar(res)}>Cancelar reserva</button>
            ) : !res && !fechada && !lotada ? (
              <button className="btn" onClick={() => { setEscolhendo(r); setOpcao('PRINCIPAL'); setMsg(null) }}>Reservar</button>
            ) : null}
          </div>
        )
      })}
    </>
  )
}
