/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.type.plugin;

import org.jetbrains.annotations.Nullable;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DECPOMDPType;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.DynamicBayesianNetwork;
import org.openmarkov.core.model.network.type.DynamicLimidType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.LIMIDType;
import org.openmarkov.core.model.network.type.MDPType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.MarkovDANType;
import org.openmarkov.core.model.network.type.MarkovNetworkType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.POMDPType;
import org.openmarkov.core.model.network.type.TuningNetworkType;

import java.util.List;

/**
 * The network types the program knows, and the search of one by the name that network files give it.
 *
 * @author Iñigo
 */
public class NetworkTypeUtils {
    
    /**
     * The only instance of every network type.
     */
    public static final List<NetworkType> NETWORK_TYPES = List.of(
            BayesianNetworkType.getUniqueInstance(),
            DECPOMDPType.getUniqueInstance(),
            DESNetworkType.getUniqueInstance(),
            DecisionAnalysisNetworkType.getUniqueInstance(),
            DynamicBayesianNetwork.getUniqueInstance(),
            DynamicLimidType.getUniqueInstance(),
            InfluenceDiagramType.getUniqueInstance(),
            LIMIDType.getUniqueInstance(),
            MDPType.getUniqueInstance(),
            MIDType.getUniqueInstance(),
            MarkovDANType.getUniqueInstance(),
            MarkovNetworkType.getUniqueInstance(),
            POMDPType.getUniqueInstance(),
            TuningNetworkType.getUniqueInstance()
    );
    
    /**
     * Returns the network type whose name is {@code name} or, when there is none, the first one whose alternative
     * names include it; {@code null} if there is none either.
     */
    public static @Nullable NetworkType getNetworkTypeByName(String name) {
        return NETWORK_TYPES.stream()
                            .filter(type -> type.getName().equals(name))
                            .findFirst()
                            .orElseGet(() -> NETWORK_TYPES.stream()
                                                          .filter(type -> type.getAlternativeNames().contains(name))
                                                          .findFirst()
                                                          .orElse(null));
    }
}
