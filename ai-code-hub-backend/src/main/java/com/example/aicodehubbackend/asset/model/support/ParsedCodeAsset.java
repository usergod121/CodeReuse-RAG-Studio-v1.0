package com.example.aicodehubbackend.asset.model.support;

import com.example.aicodehubbackend.asset.model.vo.CodeStructureNodeVO;

import java.util.ArrayList;
import java.util.List;

public class ParsedCodeAsset {

    private List<CodeStructureNodeVO> structures = new ArrayList<>();
    private List<ParsedCodeChunk> chunks = new ArrayList<>();

    public List<CodeStructureNodeVO> getStructures() {
        return structures;
    }

    public void setStructures(List<CodeStructureNodeVO> structures) {
        this.structures = structures;
    }

    public List<ParsedCodeChunk> getChunks() {
        return chunks;
    }

    public void setChunks(List<ParsedCodeChunk> chunks) {
        this.chunks = chunks;
    }
}
