import { LabelInput } from '../components/label-input';
import { useState, useRef, useEffect } from 'react';
import Navbar from '../components/Navbar';
import ReactMarkdown from 'react-markdown'; // <-- IMPORTANTE: Nova biblioteca
import { BASE_URL, apiFetch as fetch } from '../services/api';

function Agente() {
  const [mensagens, setMensagens] = useState([
    { 
      remetente: 'IA', 
      texto: 'Consulte vendas, estoque e relatórios pelos atalhos abaixo ou digite /ajuda. As consultas rápidas funcionam sem IA. Para conversar com o consultor em linguagem natural, o responsável pela instalação precisa configurar um provedor de IA.'
    }
  ]);
  const [input, setInput] = useState('');
  const [carregando, setCarregando] = useState(false);
  const [statusIa, setStatusIa] = useState('carregando');
  const [iniciais] = useState(() => {
    const partes = (sessionStorage.getItem('nome') || 'Usuário Local').trim().split(/\s+/);
    return partes.length > 1 ? (partes[0][0] + partes[1][0]).toUpperCase() : partes[0].slice(0, 2).toUpperCase();
  }); // Estado para as iniciais
  
  const fimChatRef = useRef(null);

  useEffect(() => {
    let ativo = true;
    const token = sessionStorage.getItem('token');
    async function carregarIntegracoes() {
      try {
        const resposta = await fetch(BASE_URL + '/api/integracoes', {
          headers: { Authorization: `Bearer ${token}` },
        });
        if (!resposta.ok) throw new Error('Configuração indisponível');
        const dados = await resposta.json();
        if (typeof dados?.ia?.configurada !== 'boolean') throw new Error('Configuração inválida');
        if (ativo) setStatusIa(dados.ia.configurada ? 'configurada' : 'desativada');
      } catch {
        if (ativo) setStatusIa('indisponivel');
      }
    }
    void carregarIntegracoes();
    return () => { ativo = false; };
  }, []);

  const rolarParaFinal = () => {
    fimChatRef.current?.scrollIntoView({ behavior: 'smooth' });
  };


  useEffect(() => {
    rolarParaFinal();
  }, [mensagens, carregando]);

  const enviarMensagem = async (e, comando = null) => {
    e?.preventDefault();
    if (carregando || (!comando && !input.trim())) return;

    const perguntaUsuario = comando ? `/${comando}` : input;
    const consulta = comando || (perguntaUsuario.trim().startsWith('/')
      ? perguntaUsuario.trim().slice(1).toLowerCase() : null);
    if (!comando) setInput('');
    
    setMensagens(prev => [...prev, { remetente: 'USUARIO', texto: perguntaUsuario }]);
    setCarregando(true);

    const token = sessionStorage.getItem('token');

    try {
      const resposta = await fetch(BASE_URL + (consulta ? `/api/agente/consultas/${encodeURIComponent(consulta)}` : '/api/agente/perguntar'), {
        method: consulta ? 'GET' : 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}` 
        },
        ...(consulta ? {} : { body: JSON.stringify({ pergunta: perguntaUsuario }) })
      });

      if (resposta.ok) {
        const dados = await resposta.json();
        if (typeof dados.resposta !== 'string' || !dados.resposta.trim()) {
          setMensagens(prev => [...prev, { remetente: 'IA', texto: 'O servidor retornou uma resposta inválida. Tente novamente.' }]);
          return;
        }
        setMensagens(prev => [...prev, { remetente: 'IA', texto: dados.resposta }]);
      } else {
        const erros = {
          400: 'Consulta desconhecida. Use os atalhos ou digite /ajuda para ver os comandos disponíveis.',
          401: 'Sua sessão expirou. Entre novamente no sistema.',
          403: 'Seu usuário não tem permissão para acessar esta consulta.',
          404: 'Esta consulta não está disponível no servidor. Verifique se o backend foi atualizado e se o site aponta para a API correta.',
          405: 'Esta consulta não está disponível no servidor. Verifique se o backend foi atualizado e se o site aponta para a API correta.',
          429: 'Muitas consultas em pouco tempo. Aguarde um minuto e tente novamente.',
        };
        setMensagens(prev => [...prev, { remetente: 'IA', texto: erros[resposta.status] || 'Não foi possível consultar os dados da loja agora. Tente novamente.' }]);
      }
    } catch {
      setMensagens(prev => [...prev, { remetente: 'IA', texto: 'Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.' }]);
    } finally {
      setCarregando(false);
    }
  };

  return (
    <div className="app-shell chat-shell" style={{ height: '100vh', display: 'flex', flexDirection: 'row', backgroundColor: '#f4f7f6', fontFamily: 'sans-serif', overflow: 'hidden' }}>
      
      <div style={{ flexShrink: 0 }}>
        <Navbar />
      </div>

      <main className="app-main" style={{ flex: 1, padding: '40px', overflowY: 'hidden', display: 'flex', justifyContent: 'center', alignItems: 'center' }}>
        
        <div style={{ width: '100%', maxWidth: '1000px', height: '100%', display: 'flex', flexDirection: 'column', gap: '20px' }}>
          
          <div className="responsive-row" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end', flexShrink: 0 }}>
            <div>
              <div style={{ fontSize: '11px', fontWeight: 'bold', color: '#8e44ad', letterSpacing: '0.5px', marginBottom: '8px', textTransform: 'uppercase' }}>
                Inteligência Artificial
              </div>
              <h1 style={{ margin: 0, color: '#333', fontSize: '28px' }}>Consultor de Negócios</h1>
            </div>
            <div role="status" style={{ display: 'flex', alignItems: 'center', gap: '10px', backgroundColor: '#f3e8ff', padding: '8px 15px', borderRadius: '20px' }}>
              <span style={{ fontSize: '13px', fontWeight: 'bold', color: '#71368a' }}>
                {{ carregando: 'Verificando configuração…', configurada: 'IA configurada', desativada: 'Consultas locais · IA opcional', indisponivel: 'Configuração da IA indisponível' }[statusIa]}
              </span>
            </div>
          </div>

          <div style={{ flex: 1, backgroundColor: 'white', borderRadius: '15px', boxShadow: '0 4px 15px rgba(0,0,0,0.03)', display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
            
            <div style={{ flex: 1, padding: '30px', overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: '20px', backgroundColor: '#fafbfc' }}>
              
              {mensagens.map((msg, index) => (
                <div key={index} style={{ display: 'flex', flexDirection: msg.remetente === 'USUARIO' ? 'row-reverse' : 'row', gap: '15px', alignItems: 'flex-start' }}>
                  
                  {/* AVATAR ATUALIZADO (Iniciais ou Brilho da IA) */}
                  <div style={{ 
                    width: '40px', height: '40px', borderRadius: '50%', display: 'flex', justifyContent: 'center', alignItems: 'center', fontSize: msg.remetente === 'USUARIO' ? '14px' : '20px', flexShrink: 0, fontWeight: 'bold',
                    backgroundColor: msg.remetente === 'USUARIO' ? '#8e44ad' : '#f3e8ff',
                    color: msg.remetente === 'USUARIO' ? 'white' : 'inherit',
                    border: msg.remetente === 'IA' ? '1px solid #e0c3fc' : 'none',
                    marginTop: '5px'
                  }}>
                    {msg.remetente === 'USUARIO' ? iniciais : '✨'}
                  </div>

                  {/* BALÃO DE MENSAGEM ATUALIZADO */}
                  <div style={{
                    maxWidth: '75%', padding: '18px 25px', fontSize: '15px', lineHeight: '1.6',
                    backgroundColor: msg.remetente === 'USUARIO' ? '#8e44ad' : 'white',
                    color: msg.remetente === 'USUARIO' ? 'white' : '#333',
                    borderRadius: msg.remetente === 'USUARIO' ? '20px 20px 0 20px' : '20px 20px 20px 0',
                    boxShadow: msg.remetente === 'IA' ? '0 2px 10px rgba(0,0,0,0.05)' : 'none',
                    border: msg.remetente === 'IA' ? '1px solid #eee' : 'none'
                  }}>
                    {msg.remetente === 'IA' ? (
                      // O ReactMarkdown vai transformar os ** em Negrito e os ### em Títulos!
                      <ReactMarkdown>{msg.texto}</ReactMarkdown> 
                    ) : (
                      msg.texto
                    )}
                  </div>
                </div>
              ))}

              {carregando && (
                <div className="responsive-row" style={{ display: 'flex', gap: '15px', alignItems: 'flex-end' }}>
                  <div style={{ width: '40px', height: '40px', borderRadius: '50%', display: 'flex', justifyContent: 'center', alignItems: 'center', fontSize: '20px', backgroundColor: '#f3e8ff', border: '1px solid #e0c3fc' }}>✨</div>
                  <div style={{ padding: '18px 25px', backgroundColor: 'white', borderRadius: '20px 20px 20px 0', border: '1px solid #eee', color: '#888', fontStyle: 'italic', fontSize: '14px' }}>
                    Analisando dados da loja...
                  </div>
                </div>
              )}

              <div ref={fimChatRef} />
            </div>

            <div style={{ padding: '20px', backgroundColor: 'white', borderTop: '1px solid #f0f0f0' }}>
              <div className="button-group button-group--queries" aria-label="Consultas rápidas" style={{ display: 'flex', flexWrap: 'wrap', gap: '8px', marginBottom: '15px' }}>
                {[
                  ['resumo', '📈 Resumo'], ['estoque', '📦 Estoque'], ['promocoes', '🏷️ Promoções'],
                  ['alertas', '⚠️ Estoque baixo'], ['vendas', '🛒 Vendas'], ['mais-vendidos', '🏆 Mais vendidos'], ['insights', '📊 Tendências'],
                  ['agenda', '📅 Agenda'], ['equipe', '👥 Equipe'],
                ].map(([comando, titulo]) => (
                  <button key={comando} type="button" disabled={carregando}
                    onClick={() => enviarMensagem(null, comando)}
                    style={{ padding: '8px 12px', border: '1px solid #e0c3fc', borderRadius: '18px', backgroundColor: '#f3e8ff', color: '#71368a', cursor: carregando ? 'wait' : 'pointer' }}>
                    {titulo}
                  </button>
                ))}
              </div>
              <form onSubmit={enviarMensagem} style={{ display: 'flex', gap: '15px' }}>
                <LabelInput
                  type="text" 
                  placeholder="Pergunte sobre vendas, promoções, equipe ou peça conselhos de negócio..." 
                  value={input}
                  onChange={(e) => setInput(e.target.value)}
                  disabled={carregando}
                  style={{ flex: 1, padding: '18px 25px', borderRadius: '30px', border: '1px solid #e0e0e0', backgroundColor: '#fafafa', fontSize: '15px', outline: 'none', transition: 'border 0.2s ease' }}
                />
                <button 
                  type="submit" 
                  disabled={carregando || !input.trim()}
                  style={{ padding: '0 35px', backgroundColor: input.trim() && !carregando ? '#8e44ad' : '#ccc', color: 'white', border: 'none', borderRadius: '30px', fontWeight: 'bold', fontSize: '15px', cursor: input.trim() && !carregando ? 'pointer' : 'not-allowed', transition: 'background 0.3s ease' }}
                >
                  Enviar
                </button>
              </form>
            </div>

          </div>
        </div>
      </main>
    </div>
  );
}

export default Agente;
