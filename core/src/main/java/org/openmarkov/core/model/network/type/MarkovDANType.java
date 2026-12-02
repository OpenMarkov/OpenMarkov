/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.model.network.type;

import org.openmarkov.core.model.network.constraint.*;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeInfo;

/**
 * Network type of Markov decision analysis networks: DANs, which may have revelation links and link restrictions,
 * whose variables may be temporal or atemporal.
 */
@NetworkTypeInfo(name = "Markov DAN", visualName = "Markov DAN")
public final class MarkovDANType extends NetworkType {
    private static final MarkovDANType INSTANCE = new MarkovDANType();
    
    // Constructor
    private MarkovDANType() {
        super();
        overrideConstraintBehavior(NoRevelationArc.class, ConstraintBehavior.NO);
        overrideConstraintBehavior(NoLinkRestriction.class, ConstraintBehavior.NO);
        overrideConstraintBehavior(OnlyAtemporalVariables.class, ConstraintBehavior.NO);
        overrideConstraintBehavior(OnlyTemporalVariables.class, ConstraintBehavior.NO);
    }
    
    // Methods
    public static MarkovDANType getUniqueInstance() {
        return INSTANCE;
    }
    
}

