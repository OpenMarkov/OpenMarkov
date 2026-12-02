/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package github;

import org.json.JSONArray;
import org.json.JSONObject;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.LIMIDType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.POMDPType;

import java.io.*;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * The networks of the GitHub repository OpenMarkov/probmodelxmlnetworks. The first use brings a local copy, kept with
 * the resources of this module, up to date when GitHub can be reached; each network is then read from that copy when
 * possible and from GitHub otherwise.
 *
 * @author Jorge Pérez Martín
 */
public class NetsRepository {
    
    private static final List<NetsCache.RepositoryFile> NETWORK_FILES = NetsCache.resolveCache().toList();
    
    /**
     * Returns the URLs of all the networks ({@code .pgmx} files) of the repository.
     */
    public static List<URL> getNetworks() {
        return NetsRepository.getNetworks((String) null);
    }
    
    /**
     * Returns the URLs of the networks in the folder of the repository for {@code networkType}, or {@code null} if the
     * repository has no folder for that type.
     */
    public static List<URL> getNetworks(NetworkType networkType) {
        String networksDirName = switch (networkType) {
            case BayesianNetworkType ignored -> "bn";
            case DecisionAnalysisNetworkType ignored -> "dan";
            case InfluenceDiagramType ignored -> "id";
            case LIMIDType ignored -> "limids";
            case MIDType ignored -> "mid";
            case POMDPType ignored -> "pomdp";
            default -> null;
        };
        if (networksDirName == null) {
            return null;
        }
        return getNetworks(networksDirName);
    }
    
    /**
     * Returns the URLs of the networks in the top folder {@code networkFilterType} of the repository, or of all the
     * networks if it is {@code null}.
     */
    private static List<URL> getNetworks(String networkFilterType) {
        var networks = NETWORK_FILES.stream().filter(jsonFileRead
                                                             -> jsonFileRead.gitHubFileRef()
                                                                            .relativePath()
                                                                            .getLast()
                                                                            .endsWith(".pgmx"));

        if (networkFilterType != null) {
            networks = networks.filter(jsonFileRead -> jsonFileRead.gitHubFileRef().relativePath()
                                                                   .getFirst()
                                                                   .equals(networkFilterType));
        }
        return new ArrayList<>(networks.map(NetsCache.RepositoryFile::resolveURL).toList());
        
        /*
        try {
            var networks = GitHubApi.streamOfGitHubFiles("OpenMarkov/probmodelxmlnetworks", "main")
                        .filter(jsonFileRead -> jsonFileRead.relativePath()
                                                            .getLast()
                                                            .endsWith(".pgmx"));
            if (networkFilterType != null) {
                networks = networks.filter(jsonFileRead -> jsonFileRead.relativePath()
                                                                       .getFirst()
                                                                       .equals(networkFilterType));
            }
            return new ArrayList<>(networks.map(GitHubApi.GitHubFileRef::href).toList());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        */
        
    }
    
    
}
