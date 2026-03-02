package com.agristock.ui;
import com.agristock.model.Produit;
import javax.swing.*; import javax.swing.table.DefaultTableCellRenderer; import java.awt.*;
public class StockAlertRenderer extends DefaultTableCellRenderer {
    private static final Color ALERT_BG=new Color(255,235,235), ALERT_FG=new Color(180,0,0);
    private static final Color ODD=new Color(245,250,246), EVEN=Color.WHITE;
    @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean foc,int row,int col) {
        super.getTableCellRendererComponent(t,v,sel,foc,row,col);
        int mr=t.convertRowIndexToModel(row);
        Produit p=((ProduitTableModel)t.getModel()).getProduitAt(mr);
        if(!sel){
            if(p.isStockBas()){setBackground(ALERT_BG);setForeground(ALERT_FG);}
            else{setBackground(row%2==0?EVEN:ODD);setForeground(t.getForeground());}
        }
        setHorizontalAlignment((col==4||col==6||col==7)?SwingConstants.RIGHT:SwingConstants.LEFT);
        return this;
    }
}
