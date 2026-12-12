const trecho = document.getElementById('trecho');
const estado = document.getElementById('estado');
const origemAplicacao = new URL(window.location.href).origin;

// O widget instala a captura de cliques depois de carregar o avatar.
const estiloCaptura = '@text-capture.style';
function informarEstado() {
  const pronto = Boolean(document.getElementById(estiloCaptura));
  estado.hidden = pronto;
  window.parent.postMessage(pronto ? 'arsenal-libras-pronto' : 'arsenal-libras-aguardando', origemAplicacao);
}
const observador = new MutationObserver(informarEstado);
observador.observe(document.head, { childList: true });

window.addEventListener('message', evento => {
  if (evento.source !== window.parent || evento.origin !== origemAplicacao ||
      evento.data?.tipo !== 'arsenal-libras-traduzir' || typeof evento.data.texto !== 'string' ||
      !document.getElementById(estiloCaptura)) {
    return;
  }
  trecho.textContent = evento.data.texto.trim().slice(0, 500);
  trecho.click();
  trecho.textContent = '';
});

// O carregador oficial pode criar o botão depois de DOMContentLoaded.
const inicio = new MutationObserver(abrirAvatar);
inicio.observe(document.body, { childList: true });

const tempoLimite = window.setTimeout(() => {
  inicio.disconnect();
  estado.textContent = 'O VLibras está indisponível. Verifique a conexão e reabra o painel.';
}, 12000);

function abrirAvatar() {
  const botao = window.VLibrasWidget?.initBtn;
  if (botao) {
    inicio.disconnect();
    window.clearTimeout(tempoLimite);
    botao.click();
  }
}

abrirAvatar();
