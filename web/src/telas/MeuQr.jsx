import { useEffect, useState } from 'react'
import QRCode from 'qrcode'
import { api } from '../api'

// Funcionalidade 5 (lado do usuário): QR dinâmico renovado a cada 30 s (RN10).
export default function MeuQr({ usuario }) {
  const [qr, setQr] = useState(null)
  const [img, setImg] = useState('')
  const [restante, setRestante] = useState(0)
  const [erro, setErro] = useState('')
  const [copiado, setCopiado] = useState(false)

  useEffect(() => {
    let vivo = true
    let timer
    async function buscar() {
      try {
        const q = await api('/acesso/qr')
        if (!vivo) return
        setQr(q)
        setImg(await QRCode.toDataURL(q.token, { margin: 1, width: 520, color: { dark: '#1b5e20' } }))
        setErro('')
      } catch (e) {
        setErro(e.message)
      }
    }
    buscar()
    timer = setInterval(() => {
      setQr((atual) => {
        if (!atual) return atual
        const s = atual.expiraEmEpoch - Math.floor(Date.now() / 1000)
        setRestante(Math.max(0, s))
        if (s <= 0) buscar()
        return atual
      })
    }, 1000)
    return () => { vivo = false; clearInterval(timer) }
  }, [])

  return (
    <div className="card qr">
      <h2>Meu QR Code</h2>
      <div className="suave" style={{ textAlign: 'center' }}>{usuario.nome} · {usuario.perfil.toLowerCase()}</div>
      {erro && <div className="aviso erro">{erro}</div>}
      {img && <img src={img} alt="QR Code de acesso ao RU" style={{ margin: '14px 0' }} />}
      <div>Atualiza em <span className="contador">{restante} s</span></div>
      <div className="suave" style={{ textAlign: 'center', marginTop: 8 }}>
        Apresente na catraca. O código vale por 30 segundos e só pode ser usado uma vez.
      </div>
      {qr && (
        <button className="btn sec" onClick={() => { navigator.clipboard?.writeText(qr.token); setCopiado(true); setTimeout(() => setCopiado(false), 1500) }}>
          {copiado ? 'Copiado!' : 'Copiar código (para testar na catraca)'}
        </button>
      )}
    </div>
  )
}
