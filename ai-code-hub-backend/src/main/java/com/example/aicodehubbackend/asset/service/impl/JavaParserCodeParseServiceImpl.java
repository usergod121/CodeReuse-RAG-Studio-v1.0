package com.example.aicodehubbackend.asset.service.impl;

import com.example.aicodehubbackend.asset.model.support.ParsedCodeAsset;
import com.example.aicodehubbackend.asset.model.support.ParsedCodeChunk;
import com.example.aicodehubbackend.asset.model.vo.CodeStructureNodeVO;
import com.example.aicodehubbackend.asset.service.CodeParseService;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

@Service
public class JavaParserCodeParseServiceImpl implements CodeParseService {

    @Override
    public ParsedCodeAsset parse(Long assetId, String codeContent) {
        ParsedCodeAsset result = new ParsedCodeAsset();
        AtomicInteger order = new AtomicInteger(0);

        try {
            // JavaParser reads Java as an AST, so later we can search class/method structure instead of cutting strings.
            CompilationUnit compilationUnit = StaticJavaParser.parse(codeContent);
            compilationUnit.findAll(ClassOrInterfaceDeclaration.class).forEach(clazz -> {
                addStructure(result, assetId, clazz.getNameAsString(), 1, clazz.isInterface() ? "INTERFACE" : "CLASS", order.incrementAndGet());
                clazz.findAll(FieldDeclaration.class).forEach(field -> addStructure(result, assetId, clazz.getNameAsString() + "/" + field.getVariables().get(0).getNameAsString(), 2, "FIELD", order.incrementAndGet()));
                clazz.findAll(MethodDeclaration.class).forEach(method -> {
                    String methodName = method.getNameAsString();
                    String path = clazz.getNameAsString() + "/" + methodName;
                    addStructure(result, assetId, path, 2, "METHOD", order.incrementAndGet());
                    result.getChunks().add(new ParsedCodeChunk(assetId + "#" + methodName + "#" + order.get(), clazz.getNameAsString(), methodName, method.toString()));
                });
            });
        } catch (Exception ignored) {
            addStructure(result, assetId, "RawCode", 1, "RAW", order.incrementAndGet());
            result.getChunks().add(new ParsedCodeChunk(assetId + "#raw", "RawCode", "raw", codeContent));
        }

        if (result.getChunks().isEmpty()) {
            result.getChunks().add(new ParsedCodeChunk(assetId + "#raw", "RawCode", "raw", codeContent));
        }
        return result;
    }

    private void addStructure(ParsedCodeAsset result, Long assetId, String nodePath, Integer nodeLevel, String nodeType, Integer displayOrder) {
        CodeStructureNodeVO node = new CodeStructureNodeVO();
        node.setAssetId(assetId);
        node.setNodePath(nodePath);
        node.setNodeLevel(nodeLevel);
        node.setNodeType(nodeType);
        node.setDisplayOrder(displayOrder);
        result.getStructures().add(node);
    }
}
