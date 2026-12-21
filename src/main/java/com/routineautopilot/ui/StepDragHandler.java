package com.routineautopilot.ui;

import com.routineautopilot.RoutineAutopilotPlugin;
import com.routineautopilot.model.Routine;

import java.awt.Point;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;

class StepDragHandler extends TransferHandler
{
    private final RoutineAutopilotPlugin plugin;
    private final Routine routine;
    private final int stepIndex;
    private final JComponent row;
    private final IntConsumer selectStep;

    StepDragHandler(RoutineAutopilotPlugin plugin, Routine routine, int stepIndex, JComponent row, IntConsumer selectStep)
    {
        this.plugin = plugin;
        this.routine = routine;
        this.stepIndex = stepIndex;
        this.row = row;
        this.selectStep = selectStep;
    }

    void attach(JComponent component)
    {
        component.setTransferHandler(this);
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
        return MOVE;
    }

    @Override
    protected Transferable createTransferable(JComponent component)
    {
        return new StringSelection("routine-step:" + routine.id + ":" + stepIndex);
    }

    @Override
    public boolean canImport(TransferSupport support)
    {
        if (!support.isDrop() || !support.isDataFlavorSupported(DataFlavor.stringFlavor))
        {
            return false;
        }
        try
        {
            String value = (String) support.getTransferable().getTransferData(DataFlavor.stringFlavor);
            return value.startsWith("routine-step:" + routine.id + ":");
        }
        catch (Exception exception)
        {
            return false;
        }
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
            String value = (String) support.getTransferable().getTransferData(DataFlavor.stringFlavor);
            int sourceIndex = Integer.parseInt(value.substring(value.lastIndexOf(':') + 1));
            Point point = SwingUtilities.convertPoint(support.getComponent(), support.getDropLocation().getDropPoint(), row);
            int insertionIndex = stepIndex + (point.y > row.getHeight() / 2 ? 1 : 0);
            int destinationIndex = insertionIndex > sourceIndex ? insertionIndex - 1 : insertionIndex;
            selectStep.accept(destinationIndex);
            plugin.moveEditedStep(routine, sourceIndex, insertionIndex);
            return true;
        }
        catch (Exception exception)
        {
            return false;
        }
    }
}
