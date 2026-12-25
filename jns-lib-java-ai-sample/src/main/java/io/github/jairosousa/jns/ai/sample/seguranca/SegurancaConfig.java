package io.github.jairosousa.jns.ai.sample.seguranca;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Map;

@Configuration
public class SegurancaConfig {

    /** Usuários de estudo: cliente1, cliente2 e cliente3. Num sistema real viriam do banco ou de um provedor de login. */
    private static final Map<String, Long> CLIENTES = Map.of("cliente1", 1L, "cliente2", 2L, "cliente3", 3L);
    private static final String SENHA_DE_ESTUDO = "{noop}senha";

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        // sem isto, o corpo dos erros 4xx/5xx das rotas públicas viraria 401
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/chat/**", "/actuator/health").permitAll()
                        .requestMatchers("/api/pedidos/**", "/api/agente/**").hasRole("CLIENTE")
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .httpBasic(Customizer.withDefaults())
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // API chamada por linha de comando, sem cookie nem formulário. Com front-end no navegador, reavaliar.
                .csrf(AbstractHttpConfigurer::disable)
                .build();
    }

    @Bean
    UserDetailsService usuarios() {
        // devolve sempre um objeto novo: o Spring Security apaga a senha do usuário depois do login
        return login -> {
            if (login.equals("admin")) {
                return User.withUsername(login).password(SENHA_DE_ESTUDO).roles("ADMIN").build();
            }
            Long clienteId = CLIENTES.get(login);
            if (clienteId == null) {
                throw new UsernameNotFoundException(login);
            }
            return new ClienteAutenticado(login, SENHA_DE_ESTUDO, clienteId);
        };
    }
}
