package fr.simplex_software.workshop.http3.client;

import fr.simplex_software.workshop.http3.common.TileApi;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(configKey = "tiles-h3-down")
public interface TileH3DownClient extends TileApi {
}
