package com.example.aicodehubbackend.asset.model.support;

public class ParsedCodeChunk {

    private String chunkId;
    private String className;
    private String methodName;
    private String codeChunk;

    public ParsedCodeChunk() {
    }

    public ParsedCodeChunk(String chunkId, String className, String methodName, String codeChunk) {
        this.chunkId = chunkId;
        this.className = className;
        this.methodName = methodName;
        this.codeChunk = codeChunk;
    }

    public String getChunkId() { return chunkId; }
    public void setChunkId(String chunkId) { this.chunkId = chunkId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getMethodName() { return methodName; }
    public void setMethodName(String methodName) { this.methodName = methodName; }
    public String getCodeChunk() { return codeChunk; }
    public void setCodeChunk(String codeChunk) { this.codeChunk = codeChunk; }
}
