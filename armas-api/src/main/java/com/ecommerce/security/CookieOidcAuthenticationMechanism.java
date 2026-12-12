package com.ecommerce.security;

import io.quarkus.arc.profile.UnlessBuildProfile;
import io.quarkus.oidc.runtime.OidcAuthenticationMechanism;
import io.quarkus.security.identity.IdentityProviderManager;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.request.AuthenticationRequest;
import io.quarkus.vertx.http.runtime.security.ChallengeData;
import io.quarkus.vertx.http.runtime.security.HttpAuthenticationMechanism;
import io.quarkus.vertx.http.runtime.security.HttpCredentialTransport;
import io.smallrye.mutiny.Uni;
import io.vertx.core.http.Cookie;
import io.vertx.ext.web.RoutingContext;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Inject;
import java.util.Set;

@Alternative
@Priority(1)
@ApplicationScoped
@UnlessBuildProfile("test")
public class CookieOidcAuthenticationMechanism implements HttpAuthenticationMechanism {
    public static final String ACCESS_COOKIE = "arsenal_access";
    public static final String REFRESH_COOKIE = "arsenal_refresh";

    @Inject OidcAuthenticationMechanism oidc;

    @Override
    public Uni<SecurityIdentity> authenticate(RoutingContext context, IdentityProviderManager manager) {
        if (context.request().getHeader("Authorization") == null) {
            Cookie cookie = context.request().getCookie(ACCESS_COOKIE);
            if (cookie != null && !cookie.getValue().isBlank()) {
                context.request().headers().set("Authorization", "Bearer " + cookie.getValue());
            }
        }
        return oidc.authenticate(context, manager);
    }

    @Override public Uni<ChallengeData> getChallenge(RoutingContext context) { return oidc.getChallenge(context); }
    @Override public Set<Class<? extends AuthenticationRequest>> getCredentialTypes() { return oidc.getCredentialTypes(); }
    @Override public Uni<HttpCredentialTransport> getCredentialTransport(RoutingContext context) { return oidc.getCredentialTransport(context); }
    @Override public int getPriority() { return oidc.getPriority(); }
}
