package com.arivubuilds.ai.events.model;

public enum PipelineStage {
    DOCUMENT_INGESTED,
    CHUNKED_AND_EMBEDDED,
    ENRICHED_AND_INDEXED,
    DEAD_LETTERED
}
