/*
 * Cliente HTTP da API REST do SaborJá.
 * Todas as telas consomem a API via fetch + JSON, com o token JWT no cabeçalho Authorization.
 */
(function (global) {
  'use strict';

  const CHAVE_API = 'saborja.apiUrl';
  const CHAVE_SESSAO = 'saborja.sessao';

  function lerLocal(chave) {
    try { return localStorage.getItem(chave); } catch (e) { return null; }
  }
  function gravarLocal(chave, valor) {
    try {
      if (valor === null) localStorage.removeItem(chave); else localStorage.setItem(chave, valor);
    } catch (e) { /* armazenamento indisponível: a sessão dura só nesta página */ }
  }

  const Config = {
    get apiUrl() { return (lerLocal(CHAVE_API) || 'http://localhost:8080').replace(/\/+$/, ''); },
    set apiUrl(url) { gravarLocal(CHAVE_API, url ? url.trim() : null); },
  };

  const Sessao = {
    _dados() {
      try { return JSON.parse(lerLocal(CHAVE_SESSAO)) || null; } catch (e) { return null; }
    },
    get token() { const d = this._dados(); return d && d.token; },
    get usuario() { const d = this._dados(); return d && d.usuario; },
    salvar(tokenResponse) {
      gravarLocal(CHAVE_SESSAO, JSON.stringify({ token: tokenResponse.token, usuario: tokenResponse.usuario }));
    },
    atualizarUsuario(usuario) {
      const d = this._dados();
      if (d) { d.usuario = usuario; gravarLocal(CHAVE_SESSAO, JSON.stringify(d)); }
    },
    sair() { gravarLocal(CHAVE_SESSAO, null); },
  };

  class ApiError extends Error {
    constructor(mensagem, status, problema) {
      super(mensagem);
      this.status = status;
      this.problema = problema;
    }
  }

  /** Monta a mensagem a partir do Problem Details (RFC 9457) devolvido pela API. */
  function mensagemDoProblema(problema, status) {
    if (!problema) return 'Erro ' + status + ' ao chamar a API.';
    let msg = problema.detail || problema.title || ('Erro ' + status);
    if (problema.erros) {
      msg += '\n' + Object.entries(problema.erros).map(([campo, erro]) => '• ' + campo + ': ' + erro).join('\n');
    }
    return msg;
  }

  async function api(caminho, opcoes) {
    const { method = 'GET', body } = opcoes || {};
    const headers = { Accept: 'application/json' };
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    const token = Sessao.token;
    if (token) headers.Authorization = 'Bearer ' + token;

    let resposta;
    try {
      resposta = await fetch(Config.apiUrl + caminho, {
        method,
        headers,
        body: body !== undefined ? JSON.stringify(body) : undefined,
      });
    } catch (e) {
      throw new ApiError('Não foi possível conectar à API em ' + Config.apiUrl + '. Ela está em execução?', 0);
    }

    if (resposta.status === 204) return null;
    const texto = await resposta.text();
    let dados = null;
    if (texto) {
      try { dados = JSON.parse(texto); } catch (e) { dados = null; }
    }
    if (!resposta.ok) {
      if (resposta.status === 401 && token) {
        Sessao.sair();
        global.location.href = 'index.html?expirou=1';
      }
      throw new ApiError(mensagemDoProblema(dados, resposta.status), resposta.status, dados);
    }
    return dados;
  }

  api.get = (c) => api(c);
  api.post = (c, body) => api(c, { method: 'POST', body: body === undefined ? {} : body });
  api.put = (c, body) => api(c, { method: 'PUT', body });
  api.patch = (c, body) => api(c, { method: 'PATCH', body: body === undefined ? {} : body });
  api.del = (c) => api(c, { method: 'DELETE' });

  global.SaborJa = Object.assign(global.SaborJa || {}, { api, Sessao, Config, ApiError });
})(window);
