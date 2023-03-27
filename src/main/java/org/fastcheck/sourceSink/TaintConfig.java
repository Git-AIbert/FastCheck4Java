package org.fastcheck.sourceSink;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.ObjectCodec;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.File;
import java.io.IOException;
import java.util.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import soot.Scene;
import soot.SootMethod;
import soot.Type;

public class TaintConfig {
    private static final Logger logger = LoggerFactory.getLogger(TaintConfig.class);

    private final Map<SootMethod, Set<Source>> method2Source;

    private final Map<SootMethod, Set<Sink>> method2Sink;

    private final Map<SootMethod, Set<TaintTransfer>> method2Transfer;

    private TaintConfig(Set<Source> sources, Set<Sink> sinks, Set<TaintTransfer> transfers) {
        this.method2Source = new HashMap<>();
        this.method2Sink = new HashMap<>();
        this.method2Transfer = new HashMap<>();
        for (Source source : sources) {
            SootMethod method = source.method;
            Set<Source> sous = method2Source.get(method);
            if(sous == null){
                sous = new HashSet<>();
                method2Source.put(method, sous);
            }
            sous.add(source);
        }
        for (Sink sink : sinks) {
            SootMethod method = sink.method;
            Set<Sink> sins = method2Sink.get(method);
            if(sins == null){
                sins = new HashSet<>();
                method2Sink.put(method, sins);
            }
            sins.add(sink);
        }
        for (TaintTransfer transfer : transfers) {
            SootMethod method = transfer.method;
            Set<TaintTransfer> trans = method2Transfer.get(method);
            if(trans == null){
                trans = new HashSet<>();
                method2Transfer.put(method, trans);
            }
            trans.add(transfer);
        }
    }

    public static TaintConfig readConfig(String path/*, ClassHierarchy hierarchy, TypeSystem typeSystem*/) throws Exception {
        File file = new File(path);
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        SimpleModule module = new SimpleModule();
        module.addDeserializer(TaintConfig.class, new Deserializer(/*hierarchy, typeSystem*/));
        mapper.registerModule(module);
        try {
            return mapper.readValue(file, TaintConfig.class);
        } catch (IOException e) {
            throw new Exception("Failed to read taint analysis config file " + file, e);
        }
    }

    private static class Deserializer extends JsonDeserializer<TaintConfig> {

//        private final ClassHierarchy hierarchy;

//        private final TypeSystem typeSystem;

        private Deserializer(/*ClassHierarchy hierarchy, TypeSystem typeSystem*/) {
//            this.hierarchy = hierarchy;
//            this.typeSystem = typeSystem;
        }

        @Override
        public TaintConfig deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            ObjectCodec oc = p.getCodec();
            JsonNode node = oc.readTree(p);
            Set<Source> sources = deserializeSources(node.get("sources"));
            Set<Sink> sinks = deserializeSinks(node.get("sinks"));
            Set<TaintTransfer> transfers = deserializeTransfers(node.get("transfers"));
            return new TaintConfig(sources, sinks, transfers);
        }

        /**
         * Deserializes a {@link JsonNode} (assume it is an {@link ArrayNode})
         * to a set of {@link Source}.
         *
         * @param node the node to be deserialized
         * @return set of deserialized {@link Source}
         */
        private Set<Source> deserializeSources(JsonNode node) {
            if (node instanceof ArrayNode) {
                ArrayNode arrayNode = (ArrayNode)node;
                Set<Source> sources = new HashSet<>(arrayNode.size());
                for (JsonNode elem : arrayNode) {
                    String methodSig = elem.get("method").asText();
                    if(Scene.v().containsMethod(methodSig)){
//                        SootMethod method = hierarchy.getMethod(methodSig);
                        SootMethod method = Scene.v().getMethod(methodSig);
                        if (method != null) {
                            // if the method (given in config file) is absent in
                            // the class hierarchy, just ignore it.
                            Type type = Scene.v().getType(elem.get("type").asText());
                            sources.add(new Source(method, type));
                        } else {
                            logger.warn("Cannot find source method '{}'", methodSig);
                        }
                    }
                }
                return Collections.unmodifiableSet(sources);
            } else {
                // if node is not an instance of ArrayNode, just return an empty set.
                return Collections.emptySet();
            }
        }

        /**
         * Deserializes a {@link JsonNode} (assume it is an {@link ArrayNode})
         * to a set of {@link Sink}.
         *
         * @param node the node to be deserialized
         * @return set of deserialized {@link Sink}
         */
        private Set<Sink> deserializeSinks(JsonNode node) {
            if (node instanceof ArrayNode) {
                ArrayNode arrayNode = (ArrayNode)node;
                Set<Sink> sinks = new HashSet<>(arrayNode.size());
                for (JsonNode elem : arrayNode) {
                    String methodSig = elem.get("method").asText();
                    if(Scene.v().containsMethod(methodSig)){
    //                    SootMethod method = hierarchy.getMethod(methodSig);
                        SootMethod method = Scene.v().getMethod(methodSig);
                        if (method != null) {
                            // if the method (given in config file) is absent in
                            // the class hierarchy, just ignore it.
                            int index = elem.get("index").asInt();
                            sinks.add(new Sink(method, index));
                        } else {
                            logger.warn("Cannot find sink method '{}'", methodSig);
                        }
                    }
                }
                return Collections.unmodifiableSet(sinks);
            } else {
                // if node is not an instance of ArrayNode, just return an empty set.
                return Collections.emptySet();
            }
        }

        /**
         * Deserializes a {@link JsonNode} (assume it is an {@link ArrayNode})
         * to a set of {@link TaintTransfer}.
         *
         * @param node the node to be deserialized
         * @return set of deserialized {@link TaintTransfer}
         */
        private Set<TaintTransfer> deserializeTransfers(JsonNode node) {
            if (node instanceof ArrayNode) {
                ArrayNode arrayNode = (ArrayNode)node;
                Set<TaintTransfer> transfers = new HashSet<>(arrayNode.size());
                for (JsonNode elem : arrayNode) {
                    String methodSig = elem.get("method").asText();
                    if(Scene.v().containsMethod(methodSig)){
    //                    SootMethod method = hierarchy.getMethod(methodSig);
                        SootMethod method = Scene.v().getMethod(methodSig);
                        if (method != null) {
                            // if the method (given in config file) is absent in
                            // the class hierarchy, just ignore it.
                            int from = TaintTransfer.toInt(elem.get("from").asText());
                            int to = TaintTransfer.toInt(elem.get("to").asText());
    //                        Type type = typeSystem.getType(elem.get("type").asText());
                            Type type = Scene.v().getType(elem.get("type").asText());
                            transfers.add(new TaintTransfer(method, from, to, type));
                        } else {
                            logger.warn("Cannot find taint-transfer method '{}'", methodSig);
                        }
                    }
                }
                return Collections.unmodifiableSet(transfers);
            } else {
                // if node is not an instance of ArrayNode, just return an empty set.
                return Collections.emptySet();
            }
        }
    }

    public boolean isSourceMethod(SootMethod method){
        return method2Source.containsKey(method);
    }

    public Set<Source> getSources(SootMethod method){
        return method2Source.get(method);
    }

    public boolean isSinkMethod(SootMethod method){
        return method2Sink.containsKey(method);
    }

    public boolean isSink(SootMethod method, int index){
        if(method2Sink.containsKey(method)){
            Set<Sink> sinkSet = method2Sink.get(method);
            for (Sink sink : sinkSet) {
                if(sink.index == index)
                    return true;
            }
        }
        return false;
    }

    public Set<Sink> getSinks(SootMethod method){
        return method2Sink.get(method);
    }

    public boolean isTransferMethod(SootMethod method){
        return method2Transfer.containsKey(method);
    }

    public Set<TaintTransfer> getTransfers(SootMethod method){
        return method2Transfer.get(method);
    }
}
