// Tema global «industrial oscuro» de SI-12 (base común: lo comparten todos los módulos).
// Base gris acero, acento naranja de seguridad y colores de éxito, aviso y error semánticos
// (los de Ant Design). El naranja de los botones y enlaces es #c2410c, con contraste AA (5,2:1)
// sobre blanco; el naranja vivo #f97316 solo se usa como adorno (bordes, marcas, logotipo).

export const COLORES = {
  acero: '#1f2933',
  aceroMedio: '#323f4b',
  aceroClaro: '#52606d',
  naranja: '#f97316',
  naranjaTexto: '#c2410c',
  naranjaHover: '#ea580c',
  naranjaActivo: '#9a3412',
  fondo: '#eef1f4',
}

const FUENTE =
  "'Inter', system-ui, -apple-system, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, 'Noto Sans', sans-serif"

export const TEMA = {
  token: {
    colorPrimary: COLORES.naranjaTexto,
    colorLink: COLORES.naranjaTexto,
    colorLinkHover: COLORES.naranjaHover,
    colorLinkActive: COLORES.naranjaActivo,
    colorTextBase: COLORES.acero,
    colorBgLayout: COLORES.fondo,
    colorBorderSecondary: '#e1e5ea',
    fontFamily: FUENTE,
    borderRadius: 8,
    borderRadiusLG: 10,
    borderRadiusSM: 5,
    boxShadow: '0 6px 16px rgba(31, 41, 51, 0.12), 0 3px 6px -4px rgba(31, 41, 51, 0.16), 0 9px 28px 8px rgba(31, 41, 51, 0.06)',
    boxShadowSecondary:
      '0 6px 16px rgba(31, 41, 51, 0.14), 0 3px 6px -4px rgba(31, 41, 51, 0.18), 0 9px 28px 8px rgba(31, 41, 51, 0.08)',
    boxShadowTertiary: '0 1px 2px rgba(31, 41, 51, 0.08), 0 2px 6px rgba(31, 41, 51, 0.06)',
  },
  components: {
    Layout: {
      siderBg: COLORES.acero,
      headerBg: '#ffffff',
      headerHeight: 60,
      headerPadding: '0 24px',
      bodyBg: COLORES.fondo,
      triggerBg: COLORES.aceroMedio,
    },
    Menu: {
      darkItemBg: COLORES.acero,
      darkSubMenuItemBg: COLORES.acero,
      darkPopupBg: COLORES.acero,
      darkItemColor: 'rgba(255, 255, 255, 0.72)',
      darkItemHoverColor: '#ffffff',
      darkItemHoverBg: COLORES.aceroMedio,
      darkItemSelectedBg: 'rgba(249, 115, 22, 0.16)',
      darkItemSelectedColor: '#fdba74',
      itemBorderRadius: 6,
      itemMarginInline: 8,
      itemHeight: 42,
    },
    Card: {
      headerFontSize: 15,
    },
    Table: {
      headerBg: '#f3f5f7',
      headerColor: COLORES.aceroMedio,
    },
    Button: {
      primaryShadow: '0 2px 0 rgba(154, 52, 18, 0.18)',
      fontWeight: 500,
    },
    Statistic: {
      contentFontSize: 26,
    },
    Segmented: {
      itemSelectedColor: COLORES.acero,
    },
  },
}
