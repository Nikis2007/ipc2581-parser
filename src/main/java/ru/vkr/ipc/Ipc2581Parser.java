package ru.vkr.ipc;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Ipc2581Parser {

    public Ipc2581Graph parse(InputStream xmlStream) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        XMLStreamReader reader = factory.createXMLStreamReader(xmlStream);

        Map<String, ComponentNode> componentsByRefDes = new LinkedHashMap<>();
        Map<String, NetConnection> netsByName = new LinkedHashMap<>();
        Map<String, Set<PinRef>> netPinSets = new HashMap<>();

        String currentComponentRef = null;
        NetConnection currentNet = null;

        while (reader.hasNext()) {
            int event = reader.next();

            if (event == XMLStreamConstants.START_ELEMENT) {
                String tag = reader.getLocalName();

                if ("Component".equals(tag)) {
                    ComponentNode component = parseComponent(reader);
                    if (component.refDes != null) {
                        componentsByRefDes.put(component.refDes, mergeComponent(componentsByRefDes.get(component.refDes), component));
                        currentComponentRef = component.refDes;
                    }
                } else if ("RefDes".equals(tag)) {
                    ComponentNode component = parseRefDes(reader);
                    if (component.refDes != null) {
                        componentsByRefDes.put(component.refDes, mergeComponent(componentsByRefDes.get(component.refDes), component));
                    }
                } else if ("Xform".equals(tag) && currentComponentRef != null) {
                    ComponentNode component = componentsByRefDes.get(currentComponentRef);
                    if (component != null) {
                        component.rotation = parseDouble(attr(reader, "rotation"));
                        component.mirror = parseBoolean(attr(reader, "mirror"));
                    }
                } else if ("Location".equals(tag) && currentComponentRef != null) {
                    ComponentNode component = componentsByRefDes.get(currentComponentRef);
                    if (component != null) {
                        component.x = parseDouble(attr(reader, "x"));
                        component.y = parseDouble(attr(reader, "y"));
                    }
                } else if ("LogicalNet".equals(tag) || "Net".equals(tag)) {
                    String netName = firstNonBlank(
                            attr(reader, "name"),
                            attr(reader, "netName"),
                            attr(reader, "id")
                    );
                    currentNet = getOrCreateNet(netsByName, netName);
                } else if ("PadStack".equals(tag)) {
                    String netName = firstNonBlank(attr(reader, "net"), attr(reader, "name"));
                    currentNet = getOrCreateNet(netsByName, netName);
                } else if (("PinRef".equals(tag) || "Pin".equals(tag)) && currentNet != null) {
                    PinRef pinRef = parsePinRef(reader);
                    if (pinRef.componentRef != null) {
                        addUniquePin(currentNet, pinRef, netPinSets);
                    }
                }
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                String tag = reader.getLocalName();

                if ("Component".equals(tag)) {
                    currentComponentRef = null;
                } else if ("LogicalNet".equals(tag) || "Net".equals(tag) || "PadStack".equals(tag)) {
                    currentNet = null;
                }
            }
        }

        Ipc2581Graph graph = new Ipc2581Graph();
        graph.components = new ArrayList<>(componentsByRefDes.values());
        graph.nets = new ArrayList<>(netsByName.values());
        graph.componentEdges = buildComponentEdges(graph.nets);

        reader.close();
        return graph;
    }

    private NetConnection getOrCreateNet(Map<String, NetConnection> netsByName, String rawName) {
        String netName = (rawName == null || rawName.isBlank()) ? "__UNKNOWN_NET__" : rawName;
        return netsByName.computeIfAbsent(netName, name -> {
            NetConnection net = new NetConnection();
            net.netName = name;
            return net;
        });
    }

    private void addUniquePin(NetConnection net, PinRef pinRef, Map<String, Set<PinRef>> netPinSets) {
        Set<PinRef> pinSet = netPinSets.computeIfAbsent(net.netName, key -> new HashSet<>());
        if (pinSet.add(pinRef)) {
            net.pins.add(pinRef);
        }
    }

    private ComponentNode parseComponent(XMLStreamReader reader) {
        ComponentNode c = new ComponentNode();
        c.refDes = firstNonBlank(attr(reader, "refDes"), attr(reader, "refdes"), attr(reader, "name"));
        c.packageRef = attr(reader, "packageRef");
        c.part = attr(reader, "part");
        c.layerRef = attr(reader, "layerRef");
        c.mountType = attr(reader, "mountType");
        return c;
    }

    private ComponentNode parseRefDes(XMLStreamReader reader) {
        ComponentNode c = new ComponentNode();
        c.refDes = firstNonBlank(attr(reader, "name"), attr(reader, "refDes"), attr(reader, "refdes"));
        c.packageRef = attr(reader, "packageRef");
        c.layerRef = attr(reader, "layerRef");
        return c;
    }

    private ComponentNode mergeComponent(ComponentNode existing, ComponentNode incoming) {
        if (existing == null) {
            return incoming;
        }

        existing.refDes = firstNonBlank(existing.refDes, incoming.refDes);
        existing.packageRef = firstNonBlank(existing.packageRef, incoming.packageRef);
        existing.part = firstNonBlank(existing.part, incoming.part);
        existing.layerRef = firstNonBlank(existing.layerRef, incoming.layerRef);
        existing.mountType = firstNonBlank(existing.mountType, incoming.mountType);
        if (existing.x == null) {
            existing.x = incoming.x;
        }
        if (existing.y == null) {
            existing.y = incoming.y;
        }
        if (existing.rotation == null) {
            existing.rotation = incoming.rotation;
        }
        existing.mirror = existing.mirror || incoming.mirror;

        return existing;
    }

    private PinRef parsePinRef(XMLStreamReader reader) {
        String component = firstNonBlank(
                attr(reader, "componentRef"),
                attr(reader, "component"),
                attr(reader, "refDes"),
                attr(reader, "refdes"),
                attr(reader, "name")
        );

        String pin = firstNonBlank(
                attr(reader, "pin"),
                attr(reader, "pinRef"),
                attr(reader, "number")
        );

        return new PinRef(component, pin);
    }

    private List<ComponentEdge> buildComponentEdges(List<NetConnection> nets) {
        List<ComponentEdge> edges = new ArrayList<>();
        Set<String> unique = new HashSet<>();

        for (NetConnection net : nets) {
            for (int i = 0; i < net.pins.size(); i++) {
                for (int j = i + 1; j < net.pins.size(); j++) {
                    String a = net.pins.get(i).componentRef;
                    String b = net.pins.get(j).componentRef;

                    if (a == null || b == null || a.equals(b)) {
                        continue;
                    }

                    String left = a.compareTo(b) <= 0 ? a : b;
                    String right = a.compareTo(b) <= 0 ? b : a;

                    String key = left + "|" + right + "|" + net.netName;
                    if (unique.add(key)) {
                        edges.add(new ComponentEdge(left, right, net.netName));
                    }
                }
            }
        }

        return edges;
    }

    private static String attr(XMLStreamReader reader, String name) {
        String value = reader.getAttributeValue(null, name);
        if (value != null) {
            return value;
        }

        for (int i = 0; i < reader.getAttributeCount(); i++) {
            if (name.equalsIgnoreCase(reader.getAttributeLocalName(i))) {
                return reader.getAttributeValue(i);
            }
        }

        return null;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static Double parseDouble(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Double.parseDouble(value);
    }

    private static boolean parseBoolean(String value) {
        if (value == null) {
            return false;
        }
        return "true".equalsIgnoreCase(value) || "1".equals(value);
    }
}
