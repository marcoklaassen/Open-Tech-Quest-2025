package com.opentechquest;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Path("/api")
public class CredentialsResource {

    @Inject
    org.eclipse.microprofile.config.Config config;

    @GET
    @Path("/team/{teamId}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getTeamCredentials(@PathParam("teamId") String teamId) {
        // Normalize team ID (e.g., "1" -> "team01", "23" -> "team23")
        String normalizedTeamId = normalizeTeamId(teamId);
        
        if (normalizedTeamId == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "Invalid team ID: " + teamId))
                    .build();
        }
        
        // Try to get credentials from ConfigMap properties
        String url = getConfigProperty("team.credentials." + normalizedTeamId + ".url");
        String username = getConfigProperty("team.credentials." + normalizedTeamId + ".username");
        String password = getConfigProperty("team.credentials." + normalizedTeamId + ".password");

        if (url == null || username == null || password == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "Team credentials not found for team: " + teamId))
                    .build();
        }

        Map<String, String> credentials = new HashMap<>();
        credentials.put("url", url);
        credentials.put("username", username);
        credentials.put("password", password);

        return Response.ok(credentials).build();
    }

    private String getConfigProperty(String key) {
        Optional<String> value = config.getOptionalValue(key, String.class);
        return value.orElse(null);
    }

    private String normalizeTeamId(String teamId) {
        try {
            int teamNumber = Integer.parseInt(teamId);
            if (teamNumber < 1 || teamNumber > 50) {
                return null;
            }
            return String.format("team%02d", teamNumber);
        } catch (NumberFormatException e) {
            // If it's already in format like "team01", return as is
            if (teamId.startsWith("team")) {
                return teamId;
            }
            return null;
        }
    }
}

