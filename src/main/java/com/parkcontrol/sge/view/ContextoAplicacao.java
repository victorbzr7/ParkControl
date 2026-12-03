package com.parkcontrol.sge.view;

import com.parkcontrol.sge.dao.GerenciadorTransacao;
import com.parkcontrol.sge.service.AutenticacaoService;
import com.parkcontrol.sge.service.MovimentacaoService;
import com.parkcontrol.sge.service.Sessao;
import com.parkcontrol.sge.service.AdministradorService;

/**
 * Objetos compartilhados pelas telas, criados uma única vez em
 * {@link com.parkcontrol.sge.App}. As telas novas (CRUDs, relatórios) recebem
 * este contexto e usam a mesma {@link Sessao} e o mesmo {@link GerenciadorTransacao}.
 */
public final class ContextoAplicacao {

    
    private final GerenciadorTransacao transacao;
    private final Sessao sessao;
    private final AutenticacaoService autenticacao;
    private final MovimentacaoService movimentacao;
    private final AdministradorService administrador;

    public ContextoAplicacao(GerenciadorTransacao transacao, Sessao sessao,
                             AutenticacaoService autenticacao,
                             MovimentacaoService movimentacao,
                             AdministradorService administrador) {
        this.transacao = transacao;
        this.sessao = sessao;
        this.autenticacao = autenticacao;
        this.movimentacao = movimentacao;
        this.administrador = administrador;
    }

    public GerenciadorTransacao getTransacao() { return transacao; }
    public Sessao getSessao() { return sessao; }
    public AutenticacaoService getAutenticacao() { return autenticacao; }
    public MovimentacaoService getMovimentacao() { return movimentacao; }
    public AdministradorService getAdministrador() {return administrador; }
}
