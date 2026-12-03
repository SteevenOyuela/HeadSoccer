package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * Campos de formulario con el estilo común de las pantallas de configuración (registro y
 * selección de jugadores): etiqueta negra sobre su campo, cajas de texto y combos claros.
 */
final class FormFields {

    static final int FIELD_HEIGHT = 28;
    /** Largo máximo de un nombre, para que quepa en las tarjetas del HUD y del perfil. */
    static final int MAX_NAME_LENGTH = 14;

    private FormFields() {
    }

    /** Etiqueta en negro encima de su campo, en una columna de dos filas. */
    static JPanel labeledField(String text, JComponent field) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(Theme.SECTION);
        label.setForeground(Theme.TEXT_BLACK);

        JPanel group = new JPanel(new GridLayout(2, 1, 0, 4));
        group.setOpaque(false);
        group.add(label);
        group.add(field);
        return group;
    }

    /** Caja de texto centrada que no acepta más de {@code maxLength} caracteres. */
    static JTextField textField(String text, int maxLength, String tooltip) {
        JTextField field = new JTextField();
        field.setFont(Theme.BODY);
        field.setForeground(Theme.TEXT_ON_LIGHT);
        field.setBackground(Theme.SURFACE);
        field.setDisabledTextColor(Theme.TEXT_ON_LIGHT);
        field.setCaretColor(Theme.TEXT_ON_LIGHT);
        field.setHorizontalAlignment(SwingConstants.CENTER);
        field.setPreferredSize(new Dimension(0, FIELD_HEIGHT));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                BorderFactory.createEmptyBorder(2, Theme.SPACE_8, 2, Theme.SPACE_8)));
        field.setToolTipText(tooltip);
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new MaxLengthFilter(maxLength));
        field.setText(text);
        return field;
    }

    /** Muestra un dato fijo en una caja de texto que no se puede editar (fondo atenuado). */
    static void makeReadOnly(JTextField field, String tooltip) {
        field.setEditable(false);
        field.setFocusable(false);
        field.setBackground(Theme.SURFACE_ALT);
        field.setToolTipText(tooltip);
    }

    /**
     * Combo de países (país favorito del registro): cada opción se ve con el ícono del tiro a la
     * izquierda y "País — Poder (DañoTiro)", por ejemplo "Camerún — Rayo (60)", pero el valor
     * elegido sigue siendo solo el país.
     */
    static JComboBox<String> countryCombo(String selected) {
        JComboBox<String> combo = styledCombo(new JComboBox<>(HeadSoccer.COUNTRIES));
        combo.setRenderer(new CountryRenderer());
        combo.setSelectedItem(selected);
        return combo;
    }

    /** @return "País — Poder (DañoTiro)"; solo el país si no está en el catálogo */
    static String countryWithSkill(String country) {
        try {
            return country + " — " + HeadSoccer.getCountrySkillName(country)
                    + " (" + HeadSoccer.getCountryShotDamage(country) + ")";
        } catch (DOPOSoccerException e) {
            return country;
        }
    }

    /** Muestra cada país con el ícono de su tiro, el nombre del tiro y su daño. */
    private static final class CountryRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;
        private static final int ICON_SIZE = 20;
        /** Íconos ya escalados (se crean una vez por país). */
        private static final java.util.Map<PowerVisual, javax.swing.ImageIcon> ICONS = new java.util.HashMap<>();

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                boolean cellHasFocus) {
            String text = value == null ? "" : countryWithSkill(value.toString());
            super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            PowerVisual visual = value == null ? null : PowerVisual.byCountry(value.toString());
            setIcon(visual == null ? null : ICONS.computeIfAbsent(visual,
                    v -> new javax.swing.ImageIcon(PowerIcons.icon(v, ICON_SIZE))));
            setIconTextGap(Theme.SPACE_8);
            return this;
        }
    }

    static <T> JComboBox<T> styledCombo(JComboBox<T> combo) {
        combo.setFont(Theme.BODY);
        combo.setBackground(Theme.SURFACE);
        combo.setForeground(Theme.TEXT_ON_LIGHT);
        combo.setMaximumRowCount(8);
        combo.setPreferredSize(new Dimension(0, FIELD_HEIGHT));
        return combo;
    }

    /** Limita la longitud del texto escrito o pegado en una caja de texto. */
    private static final class MaxLengthFilter extends DocumentFilter {
        private final int maxLength;

        MaxLengthFilter(int maxLength) {
            this.maxLength = maxLength;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                throws BadLocationException {
            replace(fb, offset, 0, text, attrs);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            if (text == null) {
                super.replace(fb, offset, length, null, attrs);
                return;
            }
            int room = maxLength - (fb.getDocument().getLength() - length);
            if (room > 0) {
                super.replace(fb, offset, length, text.length() > room ? text.substring(0, room) : text, attrs);
            }
        }
    }
}
