package fr.simplex_software.workshop.http3.service;

import fr.simplex_software.workshop.http3.common.TileApi;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(configKey = "tiles-h3")
public interface TileH3Client extends TileApi
{
}
