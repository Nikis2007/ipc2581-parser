package ru.vkr.ipc;

public class ComponentEdge {
    public String fromRefDes;
    public String toRefDes;
    public String netName;

    public ComponentEdge() {
    }

    public ComponentEdge(String fromRefDes, String toRefDes, String netName) {
        this.fromRefDes = fromRefDes;
        this.toRefDes = toRefDes;
        this.netName = netName;
    }
}
