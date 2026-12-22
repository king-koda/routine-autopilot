package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;

import java.awt.Point;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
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
    private final boolean isSubroutine;

    RoutineDragHandler(RoutineAutopilotPlugin plugin, String sourceId, String categoryId,
        String targetId, JComponent targetCard, boolean isSubroutine)
    {
        this.plugin = plugin;
        this.sourceId = sourceId;
        this.categoryId = categoryId;
        this.targetId = targetId;
        this.targetCard = targetCard;
        this.isSubroutine = isSubroutine;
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
        return sourceId == null ? null : new RoutineTransfer(sourceId, isSubroutine);
    }

    @Override
    public boolean canImport(TransferSupport support)
    {
        return support.isDrop() && support.isDataFlavorSupported(RoutineTransfer.flavorFor(isSubroutine));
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
            String routineId = (String) support.getTransferable().getTransferData(RoutineTransfer.flavorFor(isSubroutine));
            Point dropPoint = SwingUtilities.convertPoint(support.getComponent(),
                support.getDropLocation().getDropPoint(), targetCard);
            boolean isAfter = dropPoint.y > targetCard.getHeight() / 2;
            plugin.moveRoutine(routineId, categoryId, targetId, isAfter, isSubroutine);
            return true;
        }
        catch (Exception exception)
        {
            return false;
        }
    }
    private static class RoutineTransfer implements Transferable
    {
        private static final DataFlavor ROUTINE = new DataFlavor(
            "application/x-routine-autopilot-routine;class=java.lang.String", "Routine");
        private static final DataFlavor SUBROUTINE = new DataFlavor(
            "application/x-routine-autopilot-subroutine;class=java.lang.String", "Subroutine");
        private final String id;
        private final DataFlavor flavor;

        RoutineTransfer(String id, boolean isSubroutine)
        {
            this.id = id;
            this.flavor = flavorFor(isSubroutine);
        }

        static DataFlavor flavorFor(boolean isSubroutine)
        {
            return isSubroutine ? SUBROUTINE : ROUTINE;
        }

        @Override
        public DataFlavor[] getTransferDataFlavors()
        {
            return new DataFlavor[]{flavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor requestedFlavor)
        {
            return flavor.equals(requestedFlavor);
        }

        @Override
        public Object getTransferData(DataFlavor requestedFlavor) throws UnsupportedFlavorException, IOException
        {
            if (!isDataFlavorSupported(requestedFlavor))
            {
                throw new UnsupportedFlavorException(requestedFlavor);
            }
            return id;
        }
    }

}
