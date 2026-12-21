package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;

import java.awt.Point;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;

class RoutineDragHandler extends TransferHandler
{
    private final RoutineAutopilotPlugin plugin;
    private final String sourceId;
    private final String categoryId;
    private final String targetId;
    private final JComponent targetCard;

    RoutineDragHandler(RoutineAutopilotPlugin plugin, String sourceId, String categoryId,
        String targetId, JComponent targetCard)
    {
        this.plugin = plugin;
        this.sourceId = sourceId;
        this.categoryId = categoryId;
        this.targetId = targetId;
        this.targetCard = targetCard;
    }

    void attach(JComponent component, boolean isDraggable)
    {
        component.setTransferHandler(this);
        if (!isDraggable)
        {
            return;
        }
        component.addMouseMotionListener(new MouseAdapter()
        {
            @Override
            public void mouseDragged(MouseEvent event)
            {
                if ((event.getModifiersEx() & InputEvent.BUTTON1_DOWN_MASK) != 0)
                {
                    exportAsDrag(component, event, MOVE);
                }
            }
        });
    }

    @Override
    public int getSourceActions(JComponent component)
    {
        return sourceId == null ? NONE : MOVE;
    }

    @Override
    protected Transferable createTransferable(JComponent component)
    {
        return sourceId == null ? null : new StringSelection(sourceId);
    }

    @Override
    public boolean canImport(TransferSupport support)
    {
        return support.isDrop() && support.isDataFlavorSupported(DataFlavor.stringFlavor);
    }

    @Override
    public boolean importData(TransferSupport support)
    {
        if (!canImport(support))
        {
            return false;
        }
        try
        {
            String routineId = (String) support.getTransferable().getTransferData(DataFlavor.stringFlavor);
            Point dropPoint = SwingUtilities.convertPoint(support.getComponent(),
                support.getDropLocation().getDropPoint(), targetCard);
            boolean isAfter = dropPoint.y > targetCard.getHeight() / 2;
            plugin.moveRoutine(routineId, categoryId, targetId, isAfter);
            return true;
        }
        catch (Exception exception)
        {
            return false;
        }
    }
}
