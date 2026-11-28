package fr.simplex_software.workshop.http3.client;

import fr.simplex_software.workshop.http3.common.TileApi;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(configKey = "tiles-h1")
public interface TileH1Client extends TileApi {
}
