package com.routineautopilot.ui;

import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class InventorySetupPickerTest
{
    @Test
    public void filtersByCategoryAndSearchBeforeSelecting() throws Exception
    {
        SwingUtilities.invokeAndWait(() ->
        {
            AtomicReference<String> selected = new AtomicReference<>();
            InventorySetupPicker picker = new InventorySetupPicker(
                List.of("Dragon melee", "Dragon ranged", "Herb run"),
                Map.of("Dragon melee", "Slayer", "Dragon ranged", "Slayer", "Herb run", "Skilling"),
                null, selected::set, () -> {});

            JComboBox<?> categories = findComponent(picker, JComboBox.class);
            JTextField search = findComponent(picker, JTextField.class);
            JList<?> setups = findComponent(picker, JList.class);
            categories.setSelectedItem("Slayer");
            search.setText("ranged");

            search.postActionEvent();
            assertEquals(1, setups.getModel().getSize());
            assertEquals("Dragon ranged", selected.get());
        });
    }

    private <T extends Component> T findComponent(Container parent, Class<T> type)
    {
        for (Component child : parent.getComponents())
        {
            if (type.isInstance(child))
            {
                return type.cast(child);
            }
            if (child instanceof Container)
            {
                T found = findComponent((Container) child, type);
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }
}
