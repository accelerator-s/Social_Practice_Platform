// Login and registration share all welcome content except the heading.
export function authWelcome(translate, titleKey = "auth.login.welcome.title") {
  return {
    title: translate(titleKey),
    subtitle: translate("auth.login.welcome.subtitle"),
    features: [
      {
        icon: "map",
        title: translate("auth.login.welcome.explore.title"),
        text: translate("auth.login.welcome.explore.text"),
      },
      {
        icon: "clipboard",
        title: translate("auth.login.welcome.record.title"),
        text: translate("auth.login.welcome.record.text"),
      },
      {
        icon: "partners",
        title: translate("auth.login.welcome.connect.title"),
        text: translate("auth.login.welcome.connect.text"),
      },
      {
        icon: "shield",
        title: translate("auth.login.welcome.responsibility.title"),
        text: translate("auth.login.welcome.responsibility.text"),
      },
    ],
    tags: ["rural", "eco", "culture", "community", "industry"].map((key) =>
      translate(`auth.login.welcome.tags.${key}`)
    ),
  };
}
