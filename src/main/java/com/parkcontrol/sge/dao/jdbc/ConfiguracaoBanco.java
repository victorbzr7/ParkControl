package com.parkcontrol.sge.dao.jdbc;

import com.parkcontrol.sge.dao.PersistenciaException;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

/**
 * Dados de conexão com o MySQL.
 *
 * <p>Ordem de leitura (o primeiro valor encontrado vence):</p>
 * <ol>
 *   <li>variáveis de ambiente {@code SGE_DB_URL} (ou {@code SGE_DB_TEST_URL}),
 *       {@code SGE_DB_USUARIO} e {@code SGE_DB_SENHA};</li>
 *   <li>arquivo indicado pela propriedade de sistema {@code sge.config};</li>
 *   <li>{@code config/db.properties} no diretório de trabalho (gerado por
 *       {@code scripts/setup-db.ps1}).</li>
 * </ol>
 */
public final class ConfiguracaoBanco {

    private static final String ARQUIVO_PADRAO = "config/db.properties";

    private final String url;
    private final String usuario;
    private final String senha;
    private String origem = "informada no código";

    public ConfiguracaoBanco(String url, String usuario, String senha) {
        this.url = exigir(url, "url");
        this.usuario = exigir(usuario, "usuário");
        this.senha = senha == null ? "" : senha;
    }

    /** Configuração da aplicação (banco {@code sge}). */
    public static ConfiguracaoBanco daAplicacao() {
        return carregar("db.url", "SGE_DB_URL", System.getenv());
    }

    /** Configuração dos testes de integração (banco {@code sge_test}). */
    public static ConfiguracaoBanco deTeste() {
        return carregar("db.test.url", "SGE_DB_TEST_URL", System.getenv());
    }

    static ConfiguracaoBanco carregar(String chaveUrl, String variavelUrl, Map<String, String> ambiente) {
        Path caminho = caminhoArquivo().toAbsolutePath();
        boolean arquivoExiste = Files.isRegularFile(caminho);
        Properties arquivo = arquivoExiste ? lerArquivo(caminho) : new Properties();
        String urlAmbiente = primeiro(ambiente.get(variavelUrl), null);
        String url = primeiro(urlAmbiente, arquivo.getProperty(chaveUrl));
        String usuario = primeiro(ambiente.get("SGE_DB_USUARIO"), arquivo.getProperty("db.usuario"));
        String senha = primeiro(ambiente.get("SGE_DB_SENHA"), arquivo.getProperty("db.senha"));
        if (url == null || usuario == null) {
            String motivo = arquivoExiste
                    ? "o arquivo " + caminho + " não tem as chaves " + chaveUrl + " e db.usuario"
                    : "o arquivo " + caminho + " não existe (o programa foi iniciado fora da raiz do projeto, "
                    + "ou scripts/setup-db.ps1 ainda não foi executado)";
            throw new PersistenciaException("Configuração do banco não encontrada: " + motivo
                    + ". Alternativa: defina as variáveis " + variavelUrl + ", SGE_DB_USUARIO e SGE_DB_SENHA.");
        }
        ConfiguracaoBanco configuracao = new ConfiguracaoBanco(url, usuario, senha);
        configuracao.origem = urlAmbiente != null ? "variável de ambiente " + variavelUrl : "arquivo " + caminho;
        return configuracao;
    }

    /** Lê o arquivo em UTF-8, ignorando um eventual BOM (comum quando editado no Bloco de Notas). */
    private static Properties lerArquivo(Path caminho) {
        Properties props = new Properties();
        try {
            String texto = Files.readString(caminho, StandardCharsets.UTF_8);
            if (texto.startsWith("﻿")) {
                texto = texto.substring(1);
            }
            props.load(new StringReader(texto));
        } catch (IOException e) {
            throw new PersistenciaException("Não foi possível ler " + caminho + " (verifique se é texto UTF-8).", e);
        }
        return props;
    }

    /** De onde veio a configuração (arquivo ou variável de ambiente), para diagnóstico. */
    public String getOrigem() {
        return origem;
    }

    private static Path caminhoArquivo() {
        return Path.of(System.getProperty("sge.config", ARQUIVO_PADRAO));
    }

    private static String primeiro(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a.trim();
        }
        return b != null && !b.isBlank() ? b.trim() : null;
    }

    private static String exigir(String valor, String nome) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Configuração do banco sem " + nome + ".");
        }
        return valor;
    }

    public String getUrl() { return url; }
    public String getUsuario() { return usuario; }
    String getSenha() { return senha; }

    /** Nunca inclui a senha. */
    @Override
    public String toString() {
        return "ConfiguracaoBanco[url=" + url + ", usuario=" + usuario + "]";
    }
}
