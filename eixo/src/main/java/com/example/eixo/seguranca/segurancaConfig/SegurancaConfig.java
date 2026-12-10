package com.example.eixo.seguranca.segurancaConfig;

import com.example.eixo.seguranca.ConversorTokenUsuario;
import com.example.eixo.seguranca.FiltroChaveAdmin;
import com.example.eixo.seguranca.TokenService;
import com.example.eixo.usuarios.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.util.function.Supplier;

/** Todas as regras de segurança da API em um só lugar. */
@Configuration
public class SegurancaConfig {

    @Bean
    public SecurityFilterChain regrasDeSeguranca(HttpSecurity http,
                                                 UsuarioRepository usuarioRepository,
                                                 @Value("${eixo.admin.chave}") String chaveAdmin) throws Exception {

        AuthorizationManager<RequestAuthorizationContext> mesmaOficina = SegurancaConfig::mesmaOficinaDoToken;
        AuthorizationManager<RequestAuthorizationContext> adminOuMesmaOficina =
                AuthorizationManagers.anyOf(AuthorityAuthorizationManager.hasRole("ADMIN"), mesmaOficina);

        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .authorizeHttpRequests(regras -> regras
                        // A ordem importa: vale a primeira regra que combinar com a requisição
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/usuarios/login").permitAll()
                        .requestMatchers("/actuator/health", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/oficinas").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/oficinas").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/oficinas/{oficinaId}").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/oficinas/{oficinaId}/usuarios").access(adminOuMesmaOficina)
                        .requestMatchers("/oficinas/{oficinaId}", "/oficinas/{oficinaId}/**").access(mesmaOficina)
                        .requestMatchers(HttpMethod.GET, "/marcas/**", "/modelos/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(ignorarTokenNoLogin())
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(new ConversorTokenUsuario(usuarioRepository))))
                .addFilterBefore(new FiltroChaveAdmin(chaveAdmin), BearerTokenAuthenticationFilter.class);

        return http.build();
    }

    /** Libera só se o {oficinaId} da URL for a mesma oficina que está dentro do token. */
    private static AuthorizationDecision mesmaOficinaDoToken(Supplier<? extends Authentication> autenticacao,
                                                             RequestAuthorizationContext contexto) {
        String oficinaDaUrl = contexto.getVariables().get("oficinaId");
        if (autenticacao.get() instanceof JwtAuthenticationToken token) {
            Object oficinaDoToken = token.getToken().getClaim(TokenService.CLAIM_OFICINA);
            return new AuthorizationDecision(oficinaDaUrl != null && oficinaDaUrl.equals(String.valueOf(oficinaDoToken)));
        }
        return new AuthorizationDecision(false);
    }

    /** No login, ignora um token velho que o frontend tenha mandado; nas outras rotas, lê o token normalmente. */
    private static BearerTokenResolver ignorarTokenNoLogin() {
        RequestMatcher rotaDeLogin = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/usuarios/login");
        DefaultBearerTokenResolver padrao = new DefaultBearerTokenResolver();
        return request -> rotaDeLogin.matches(request) ? null : padrao.resolve(request);
    }

    /** CORS: quais sites (frontends) podem chamar a API pelo navegador. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${eixo.cors.origens}") List<String> origens) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origens.stream().map(String::trim).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
        fonte.registerCorsConfiguration("/**", config);
        return fonte;
    }
}
