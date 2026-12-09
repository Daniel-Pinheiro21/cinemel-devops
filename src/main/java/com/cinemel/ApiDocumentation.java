package com.cinemel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import jakarta.servlet.http.HttpServletRequest;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.webmvc.ui.SwaggerIndexPageTransformer;
import org.springdoc.webmvc.ui.SwaggerWelcomeCommon;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.resource.ResourceTransformerChain;
import org.springframework.web.servlet.resource.TransformedResource;

@Configuration(proxyBeanMethods = false)
class ApiDocumentation {

    @Bean
    OpenAPI cinemelOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CineMel API")
                        .version("2.0")
                        .description("""
                                API REST do CineMel: filmes, salas, assentos, sessões, reservas e usuários.

                                **Como autenticar**
                                1. Chame `POST /auth/login` (admin padrão: `admin@cinemel.com` / `Admin@123`) \
                                ou crie uma conta de cliente em `POST /auth/registrar`.
                                2. Copie o campo `token` da resposta.
                                3. Clique em **Authorize** e cole o token.

                                **Perfis de acesso**
                                - Público: consultas (GET) de filmes, salas, assentos, sessões e disponibilidade.
                                - CLIENTE: reservar (`POST /reservas`) e ver as próprias reservas (`GET /reservas/minhas`).
                                - ADMIN: cadastros, gestão de reservas e de usuários.

                                Todos os erros seguem o padrão RFC 7807 (`application/problem+json`), \
                                com `status`, `title` e `detail` em português.""")
                        .contact(new Contact().name("Projeto acadêmico CineMel")))
                .components(new Components().addSecuritySchemes("bearer", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Token obtido em POST /auth/login")));
    }

    @Bean
    SwaggerIndexPageTransformer cinemelSwaggerTheme(
            SwaggerUiConfigProperties config, SwaggerUiOAuthProperties oauth,
            SwaggerWelcomeCommon welcome, ObjectMapperProvider mapper) {
        return new SwaggerIndexPageTransformer(config, oauth, welcome, mapper) {
            @Override
            public Resource transform(HttpServletRequest request, Resource resource,
                    ResourceTransformerChain chain) throws IOException {
                Resource transformed = super.transform(request, resource, chain);
                if (!"index.html".equals(resource.getFilename())) {
                    return transformed;
                }

                String html = transformed.getContentAsString(StandardCharsets.UTF_8)
                        .replace("<html lang=\"en\">", "<html lang=\"pt-BR\">")
                        .replace("<title>Swagger UI</title>", "<title>CineMel | Console da API</title>")
                        .replace("</head>",
                                "<link rel=\"stylesheet\" href=\"../cinemel-docs.css\">\n</head>");
                return new TransformedResource(transformed, html.getBytes(StandardCharsets.UTF_8));
            }
        };
    }
}
