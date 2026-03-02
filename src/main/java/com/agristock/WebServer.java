package com.agristock;

import com.agristock.dao.DBConnection;
import com.agristock.dao.ProduitDAO;
import com.agristock.dao.MouvementDAO;
import com.agristock.model.Produit;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.file.*;
import java.sql.SQLException;
import java.util.*;

public class WebServer {

    private static final int PORT = 8080;
    private static final ProduitDAO produitDAO = new ProduitDAO();
    private static final MouvementDAO mouvementDAO = new MouvementDAO();

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Sert index.html
        server.createContext("/", exchange -> {
            if (!exchange.getRequestURI().getPath().equals("/")) {
                exchange.sendResponseHeaders(404, -1); return;
            }
            File f = new File("index.html");
            byte[] bytes = Files.readAllBytes(f.toPath());
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.getResponseBody().close();
        });

        // API produits
        server.createContext("/api/produits", exchange -> {
            setCors(exchange);
            String method = exchange.getRequestMethod();
            if (method.equalsIgnoreCase("OPTIONS")) { exchange.sendResponseHeaders(204,-1); return; }

            try {
                String path = exchange.getRequestURI().getPath();
                String[] parts = path.split("/");

                if (method.equalsIgnoreCase("GET")) {
                    String query = exchange.getRequestURI().getQuery();
                    String keyword = null;
                    if (query != null && query.contains("search="))
                        keyword = java.net.URLDecoder.decode(query.split("search=")[1].split("&")[0], "UTF-8");
                    List<Produit> list = (keyword != null && !keyword.isEmpty())
                        ? produitDAO.search(keyword) : produitDAO.findAll();
                    sendJson(exchange, 200, produitsToJson(list));

                } else if (method.equalsIgnoreCase("POST")) {
                    String body = new String(exchange.getRequestBody().readAllBytes(), "UTF-8");
                    Produit p = produitFromJson(body);
                    boolean ok = produitDAO.insert(p);
                    sendJson(exchange, 200, ok ? "{\"success\":true,\"id\":"+p.getId()+"}" : "{\"success\":false}");

                } else if (method.equalsIgnoreCase("DELETE") && parts.length >= 4) {
                    int id = Integer.parseInt(parts[3]);
                    boolean ok = produitDAO.delete(id);
                    sendJson(exchange, 200, "{\"success\":"+ok+"}");

                } else if (method.equalsIgnoreCase("PUT") && parts.length >= 4) {
                    // Modifier seuil alerte
                    int id = Integer.parseInt(parts[3]);
                    String body = new String(exchange.getRequestBody().readAllBytes(), "UTF-8");
                    int seuil = Integer.parseInt(extract(body, "seuilAlerte"));
                    produitDAO.updateSeuil(id, seuil);
                    sendJson(exchange, 200, "{\"success\":true}");
                }
            } catch (Exception e) {
                sendJson(exchange, 500, "{\"error\":\""+esc(e.getMessage())+"\"}");
            }
        });

        // API mouvements
        server.createContext("/api/mouvements", exchange -> {
            setCors(exchange);
            String method = exchange.getRequestMethod();
            if (method.equalsIgnoreCase("OPTIONS")) { exchange.sendResponseHeaders(204,-1); return; }

            try {
                if (method.equalsIgnoreCase("GET")) {
                    List<Map<String,Object>> hist = mouvementDAO.getHistorique();
                    sendJson(exchange, 200, listMapToJson(hist));

                } else if (method.equalsIgnoreCase("POST")) {
                    String body = new String(exchange.getRequestBody().readAllBytes(), "UTF-8");
                    int produitId = Integer.parseInt(extract(body, "produitId"));
                    String type   = extract(body, "type");
                    int quantite  = Integer.parseInt(extract(body, "quantite"));
                    String motif  = extract(body, "motif");
                    boolean ok = mouvementDAO.enregistrer(produitId, type, quantite, motif);
                    sendJson(exchange, 200, "{\"success\":"+ok+"}");
                }
            } catch (Exception e) {
                sendJson(exchange, 500, "{\"error\":\""+esc(e.getMessage())+"\"}");
            }
        });

        // API statistiques
        server.createContext("/api/stats", exchange -> {
            setCors(exchange);
            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) { exchange.sendResponseHeaders(204,-1); return; }
            try {
                List<Map<String,Object>> stats = mouvementDAO.getStats();
                sendJson(exchange, 200, listMapToJson(stats));
            } catch (Exception e) {
                sendJson(exchange, 500, "{\"error\":\""+esc(e.getMessage())+"\"}");
            }
        });

        // API categories
        server.createContext("/api/categories", exchange -> {
            setCors(exchange);
            try {
                var cats = produitDAO.findCategories();
                StringBuilder sb = new StringBuilder("[");
                cats.forEach((id,nom) -> sb.append("{\"id\":").append(id).append(",\"nom\":\"").append(esc(nom)).append("\"},"));
                if (sb.charAt(sb.length()-1)==',') sb.deleteCharAt(sb.length()-1);
                sendJson(exchange, 200, sb.append("]").toString());
            } catch (Exception e) {
                sendJson(exchange, 500, "{\"error\":\""+esc(e.getMessage())+"\"}");
            }
        });

        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(4));
        System.out.println("AgriStock demarre sur http://localhost:" + PORT);
        server.start();
    }

    private static void setCors(HttpExchange e) {
        e.getResponseHeaders().set("Access-Control-Allow-Origin","*");
        e.getResponseHeaders().set("Access-Control-Allow-Methods","GET,POST,PUT,DELETE,OPTIONS");
        e.getResponseHeaders().set("Access-Control-Allow-Headers","Content-Type");
        e.getResponseHeaders().set("Content-Type","application/json; charset=UTF-8");
    }

    private static void sendJson(HttpExchange e, int code, String json) throws IOException {
        byte[] bytes = json.getBytes("UTF-8");
        e.sendResponseHeaders(code, bytes.length);
        e.getResponseBody().write(bytes);
        e.getResponseBody().close();
    }

    private static String produitsToJson(List<Produit> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i=0; i<list.size(); i++) {
            Produit p = list.get(i);
            sb.append("{\"id\":").append(p.getId())
              .append(",\"reference\":\"").append(esc(p.getReference())).append("\"")
              .append(",\"nom\":\"").append(esc(p.getNom())).append("\"")
              .append(",\"categorieId\":").append(p.getCategorieId())
              .append(",\"categorieNom\":\"").append(esc(p.getCategorieNom())).append("\"")
              .append(",\"quantite\":").append(p.getQuantite())
              .append(",\"prixUnitaire\":").append(p.getPrixUnitaire())
              .append(",\"unite\":\"").append(esc(p.getUnite())).append("\"")
              .append(",\"seuilAlerte\":").append(p.getSeuilAlerte())
              .append(",\"description\":\"").append(esc(p.getDescription()!=null?p.getDescription():"")).append("\"")
              .append("}");
            if (i<list.size()-1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    private static String listMapToJson(List<Map<String,Object>> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i=0; i<list.size(); i++) {
            sb.append("{");
            List<Map.Entry<String,Object>> entries = new ArrayList<>(list.get(i).entrySet());
            for (int j=0; j<entries.size(); j++) {
                String k = entries.get(j).getKey();
                Object v = entries.get(j).getValue();
                sb.append("\"").append(k).append("\":");
                if (v instanceof Number) sb.append(v);
                else sb.append("\"").append(esc(v!=null?v.toString():"")).append("\"");
                if (j<entries.size()-1) sb.append(",");
            }
            sb.append("}");
            if (i<list.size()-1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    private static String esc(String s) {
        return s==null?"":s.replace("\\","\\\\").replace("\"","\\\"").replace("\n"," ");
    }

    private static Produit produitFromJson(String json) {
        Produit p = new Produit();
        p.setReference(extract(json,"reference"));
        p.setNom(extract(json,"nom"));
        p.setCategorieId(Integer.parseInt(extract(json,"categorieId")));
        p.setQuantite(Integer.parseInt(extract(json,"quantite")));
        p.setPrixUnitaire(Double.parseDouble(extract(json,"prixUnitaire")));
        p.setUnite(extract(json,"unite"));
        p.setSeuilAlerte(Integer.parseInt(extract(json,"seuilAlerte")));
        p.setDescription(extract(json,"description"));
        return p;
    }

    private static String extract(String json, String key) {
        String search = "\""+key+"\"";
        int i = json.indexOf(search);
        if (i<0) return "0";
        i += search.length();
        while (i<json.length() && (json.charAt(i)==':'||json.charAt(i)==' ')) i++;
        if (i>=json.length()) return "0";
        if (json.charAt(i)=='"') {
            int end = json.indexOf('"',i+1);
            return end<0?"":json.substring(i+1,end);
        } else {
            int end=i;
            while (end<json.length() && json.charAt(end)!=',' && json.charAt(end)!='}') end++;
            return json.substring(i,end).trim();
        }
    }
}
