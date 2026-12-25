package io.github.jairosousa.jns.ai.sample.seguranca;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** Usuário logado que é um cliente da loja. O clienteId vem daqui, nunca do que o usuário escreve. */
public class ClienteAutenticado extends User {

    private final Long clienteId;

    public ClienteAutenticado(String login, String senha, Long clienteId) {
        super(login, senha, AuthorityUtils.createAuthorityList("ROLE_CLIENTE"));
        this.clienteId = clienteId;
    }

    public Long clienteId() {
        return clienteId;
    }
}
