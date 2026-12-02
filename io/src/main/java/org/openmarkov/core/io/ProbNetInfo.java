/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.core.io;

import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;

import java.util.List;

/**
 * A network read from a file, with the evidence cases saved with it ({@code null} if the format keeps none), the
 * reader that read it and the writer that saves it in the same format ({@code null} if there is none).
 */
public record ProbNetInfo(ProbNet probNet, List<EvidenceCase> evidence, ProbNetReader reader, ProbNetWriter writer) {

}