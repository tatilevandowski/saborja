
/* Utilidades de interface compartilhadas pelas telas. */
(function (global) {
  'use strict';
  const { Sessao } = global.SaborJa;

  const PAGINA_INICIAL = {
    CLIENTE: 'restaurantes.html',
    RESTAURANTE: 'painel.html',
    ENTREGADOR: 'entregador.html',
    ADMIN: 'admin.html',
  };

  const MENU = {
    CLIENTE: [
      ['restaurantes.html', 'Restaurantes'],
      ['pedidos.html', 'Meus pedidos'],
      ['enderecos.html', 'Endereços'],
      ['perfil.html', 'Meu perfil']
    ],
    RESTAURANTE: [
      ['painel.html', 'Meu restaurante'],
      ['restaurantes.html', 'Catálogo'],
      ['perfil.html', 'Meu perfil']
    ],
    ENTREGADOR: [
      ['entregador.html', 'Minhas entregas'],
      ['perfil.html', 'Meu perfil']
    ],
    ADMIN: [
      ['admin.html', 'Administração'],
      ['restaurantes.html', 'Catálogo'],
      ['perfil.html', 'Meu perfil']
    ],
  };

  const STATUS_PEDIDO = {
    CRIADO: ['Aguardando pagamento/confirmação', 'alerta'],
    CONFIRMADO: ['Confirmado', 'info'],
    EM_PREPARO: ['Em preparo', 'info'],
    SAIU_PARA_ENTREGA: ['Saiu para entrega', 'info'],
    ENTREGUE: ['Entregue', 'ok'],
    CANCELADO: ['Cancelado', 'erro'],
  };

  const STATUS_PAGAMENTO = {
    PENDENTE: 'alerta',
    APROVADO: 'ok',
    RECUSADO: 'erro',
    ESTORNADO: 'erro',
  };

  const FORMAS = {
    PIX: 'PIX',
    CARTAO_CREDITO: 'Cartão de crédito',
    CARTAO_DEBITO: 'Cartão de débito',
    DINHEIRO: 'Dinheiro'
  };

  const EMOJI_CATEGORIA = {
    Pizza: '🍕',
    Japonesa: '🍣',
    Lanches: '🍔',
    Italiana: '🍝',
    Brasileira: '🍛',
    Doces: '🍰'
  };

  function esc(valor) {
    return String(valor == null ? '' : valor)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  const fmtMoeda = new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: 'BRL'
  });

  function moeda(v) {
    return fmtMoeda.format(Number(v || 0));
  }

  function dataHora(iso) {
    if (!iso) return '';
    return new Date(iso).toLocaleString('pt-BR', {
      dateStyle: 'short',
      timeStyle: 'short'
    });
  }

  function toast(mensagem, erro) {
    let caixa = document.getElementById('toasts');

    if (!caixa) {
      caixa = document.createElement('div');
      caixa.id = 'toasts';
      document.body.appendChild(caixa);
    }

    const t = document.createElement('div');
    t.className = 'toast' + (erro ? ' erro' : '');
    t.textContent = mensagem;
    caixa.appendChild(t);

    setTimeout(() => t.remove(), erro ? 6000 : 3500);
  }

  function erro(e) {
    toast(e && e.message ? e.message : String(e), true);
  }

  function etiquetaStatus(status) {
    const [texto, classe] = STATUS_PEDIDO[status] || [status, ''];
    return '<span class="etiqueta ' + classe + '">' + esc(texto) + '</span>';
  }

  function etiquetaPagamento(pg) {
    if (!pg) return '';

    return '<span class="etiqueta ' + (STATUS_PAGAMENTO[pg.status] || '') + '">' +
      esc(FORMAS[pg.forma] || pg.forma) + ' · ' + esc(pg.status) + '</span>';
  }

  function emojiRestaurante(r) {
    const cat = (r.categorias || []).find((c) => EMOJI_CATEGORIA[c.nome]);
    return cat ? EMOJI_CATEGORIA[cat.nome] : '🍽️';
  }

  /** Garante que há sessão e que o perfil pode ver a página; monta o cabeçalho. */
  function exigirLogin(perfisPermitidos) {
    const usuario = Sessao.usuario;

    if (!Sessao.token || !usuario) {
      global.location.href = 'index.html';
      throw new Error('Sem sessão');
    }

    if (perfisPermitidos && !perfisPermitidos.includes(usuario.perfil)) {
      global.location.href = PAGINA_INICIAL[usuario.perfil] || 'index.html';
      throw new Error('Perfil sem acesso');
    }

    montarCabecalho(usuario);
    return usuario;
  }

  function montarCabecalho(usuario) {
    const topo = document.getElementById('topo');
    if (!topo) return;

    const atual = global.location.pathname.split('/').pop() || 'index.html';

    const links = (MENU[usuario.perfil] || [])
      .map(([href, texto]) =>
        '<a href="' + href + '"' +
        (href === atual ? ' class="ativo"' : '') +
        '>' + esc(texto) + '</a>'
      )
      .join('');

    topo.className = 'topo';

    topo.innerHTML =
      '<a class="marca" href="' +
      (PAGINA_INICIAL[usuario.perfil] || '#') +
      '">Sabor<span>Já</span></a>' +
      '<nav>' + links + '</nav>' +
      '<div class="usuario-topo"><span>' +
      esc(usuario.nome) +
      ' <span class="etiqueta">' +
      esc(usuario.perfil) +
      '</span></span><button class="secundario pequeno" id="btn-sair">Sair</button></div>';

    document.getElementById('btn-sair').addEventListener('click', () => {
      Sessao.sair();
      global.location.href = 'index.html';
    });
  }

  /** Lê os campos de um formulário pelo atributo name (vazio vira null). */
  function lerFormulario(form) {
    const dados = {};

    for (const el of form.elements) {
      if (!el.name) continue;

      if (el.type === 'checkbox') {
        dados[el.name] = el.checked;
      } else if (el.type === 'number') {
        dados[el.name] = el.value === '' ? null : Number(el.value);
      } else {
        dados[el.name] = el.value.trim() === '' ? null : el.value.trim();
      }
    }

    return dados;
  }

  function preencherFormulario(form, dados) {
    for (const el of form.elements) {
      if (!el.name || !(el.name in dados)) continue;

      if (el.type === 'checkbox') {
        el.checked = !!dados[el.name];
      } else {
        el.value = dados[el.name] == null ? '' : dados[el.name];
      }
    }
  }

  /** Desabilita o botão enquanto a ação assíncrona roda. */
  async function comBotao(botao, acao) {
    if (botao) botao.disabled = true;

    try {
      return await acao();
    } catch (e) {
      erro(e);
      return undefined;
    } finally {
      if (botao) botao.disabled = false;
    }
  }

  global.SaborJa = Object.assign(global.SaborJa, {
    PAGINA_INICIAL,
    FORMAS,
    STATUS_PEDIDO,
    esc,
    moeda,
    dataHora,
    toast,
    erro,
    etiquetaStatus,
    etiquetaPagamento,
    emojiRestaurante,
    exigirLogin,
    lerFormulario,
    preencherFormulario,
    comBotao,
  });
})(window);
