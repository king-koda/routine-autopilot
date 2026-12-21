package com.routineautopilot.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

class SidebarColumn extends JPanel implements Scrollable
{
    SidebarColumn()
    {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
    }

    @Override
    protected void addImpl(Component component, Object constraints, int index)
    {
        if (component instanceof JComponent)
        {
            ((JComponent) component).setAlignmentX(LEFT_ALIGNMENT);
        }
        super.addImpl(component, constraints, index);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize()
    {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction)
    {
        return 18;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction)
    {
        return Math.max(18, (orientation == SwingConstants.VERTICAL ? visible.height : visible.width) - 18);
    }

    @Override
    public boolean getScrollableTracksViewportWidth()
    {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight()
    {
        return false;
    }
}
