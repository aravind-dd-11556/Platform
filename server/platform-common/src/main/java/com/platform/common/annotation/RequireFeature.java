package com.platform.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to mark methods that require a specific license feature.
 * The LicenseEnforcementAspect will intercept calls to methods with this annotation
 * and verify that the current tenant's license has the specified feature enabled.
 *
 * Example usage:
 * <pre>
 * {@code @RequireFeature("GRAPHQL_API")}
 * public GraphQLResponse executeGraphQL(String query) {
 *     // Implementation
 * }
 * </pre>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireFeature {
    /**
     * The feature code that must be enabled in the license.
     * Examples: "GRAPHQL_API", "CUSTOM_BRANDING", "ADVANCED_REPORTS", "SANDBOX", "PORTALS"
     */
    String value();
}
