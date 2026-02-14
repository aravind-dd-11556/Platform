package com.platform.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private int serverPort;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Universal SaaS Platform API")
                        .version("1.0.0")
                        .description("""
                                Multi-tenant SaaS platform with dynamic entity management, \
                                role-based access control, workflow automation, analytics, \
                                GraphQL, and Object Query Language (OQL) support.

                                ## Authentication
                                All endpoints (except `/api/v1/auth/login`, `/api/v1/auth/register`, \
                                and `/api/v1/public/**`) require a Bearer JWT token.

                                ## API Modules
                                - **Meta API**: Entity, field, view, validation rule, relationship definitions
                                - **Record API**: Dynamic CRUD operations on entity data
                                - **Auth & ACL**: Authentication, users, roles, permissions, security policies
                                - **Analytics**: Aggregation, dashboards, reports
                                - **GraphQL**: Dynamic schema with query, mutation support
                                - **OQL**: SQL-like Object Query Language for dynamic queries
                                - **Documents**: Upload, versioning, templates, e-signatures
                                - **Forms**: Form builder, public submission, analytics
                                - **Workflows**: Automation rules, approval flows
                                - **Infrastructure**: Multi-cloud provider configuration
                                - **Enterprise**: Licenses, portals, sandboxes
                                """)
                        .contact(new Contact()
                                .name("Platform Team")
                                .email("platform@example.com"))
                        .license(new License()
                                .name("Proprietary")
                                .url("https://example.com/license")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Local development server")))
                .components(new Components()
                        .addSecuritySchemes("bearer", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT token obtained from POST /api/v1/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"))
                .tags(List.of(
                        // System
                        new Tag().name("Health").description("Health check and system status"),
                        // Auth & ACL
                        new Tag().name("Authentication").description("Login, register, and session management"),
                        new Tag().name("MFA").description("Multi-factor authentication setup and management"),
                        new Tag().name("OAuth").description("OAuth 2.0 provider configuration and authentication"),
                        new Tag().name("SAML").description("SAML SSO configuration and authentication"),
                        new Tag().name("LDAP").description("LDAP/Active Directory integration"),
                        new Tag().name("API Keys").description("API key management for programmatic access"),
                        new Tag().name("User Management").description("Admin operations for user accounts"),
                        new Tag().name("Role Management").description("Admin operations for roles"),
                        new Tag().name("Security Policies").description("Password policies and login attempt tracking"),
                        new Tag().name("Field Permissions").description("Admin operations for field-level security"),
                        new Tag().name("Record Sharing").description("Share records with users or roles"),
                        new Tag().name("User Invitations").description("Invite users to the platform"),
                        new Tag().name("Organizations").description("Organization and site management"),
                        // Meta
                        new Tag().name("Meta - Entity Definitions").description("CRUD operations for entity definitions"),
                        new Tag().name("Meta - Field Definitions").description("CRUD operations for field definitions"),
                        new Tag().name("Meta - Relationships").description("CRUD operations for entity relationships"),
                        new Tag().name("Meta - Validation Rules").description("CRUD operations for validation rules"),
                        new Tag().name("Meta - Views").description("CRUD operations for saved views"),
                        new Tag().name("Meta - Automation Rules").description("CRUD for automation rules"),
                        new Tag().name("Meta - Entity Rules").description("Get automation rules for a specific entity"),
                        new Tag().name("Meta - Workflows").description("CRUD for workflows"),
                        new Tag().name("Approvals").description("Approval workflow management"),
                        new Tag().name("Forms & Surveys").description("Form CRUD, submission, and analytics"),
                        // Data
                        new Tag().name("Records").description("Dynamic CRUD for entity data"),
                        new Tag().name("Record Relationships").description("Link and unlink records (M2M relationships)"),
                        new Tag().name("Search").description("Full-text search across records"),
                        new Tag().name("OQL").description("Object Query Language API — SQL-like queries for entity data"),
                        new Tag().name("GraphQL").description("GraphQL schema management and introspection"),
                        // Analytics
                        new Tag().name("Analytics - Aggregation").description("Ad-hoc aggregation queries"),
                        new Tag().name("Analytics - Dashboards").description("Dashboard CRUD and data operations"),
                        new Tag().name("Analytics - Reports").description("Report CRUD and execution"),
                        // Documents
                        new Tag().name("Documents").description("Document upload, download, versioning and management"),
                        new Tag().name("Document Templates").description("Document template CRUD and placeholder filling"),
                        new Tag().name("E-Signatures").description("Document signature request and signing workflows"),
                        // Infrastructure & Enterprise
                        new Tag().name("Infrastructure").description("Multi-cloud infrastructure configuration management"),
                        new Tag().name("Webhooks").description("Webhook endpoint management and delivery tracking"),
                        new Tag().name("Licenses").description("License management and feature control"),
                        new Tag().name("Portals").description("Portal management for multi-portal access"),
                        new Tag().name("Sandboxes").description("Sandbox environment management"),
                        // Admin
                        new Tag().name("Cache Management").description("Cache statistics and eviction (admin only)"),
                        new Tag().name("Event Log").description("Platform event log and audit trail"),
                        new Tag().name("Developer").description("Developer tools: API documentation, SDK downloads"),
                        new Tag().name("Public Forms").description("Public form access and submission (no authentication required)")
                ));
    }
}
