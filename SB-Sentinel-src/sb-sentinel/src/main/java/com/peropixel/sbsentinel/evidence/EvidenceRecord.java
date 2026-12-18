package com.peropixel.sbsentinel.evidence;

import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.Category;

import java.util.UUID;

public record EvidenceRecord(
    String id,
    UUID uuid,
    String name,
    String checkId,
    Category category,
    Confidence confidence,
    int severity,
    long timestamp,
    String world,
    String zone,
    String summary,
    String version
) {}
