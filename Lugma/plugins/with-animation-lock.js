const { withAppBuildGradle } = require('expo/config-plugins');

const marker = '// @generated animation-lock';
const gradleBlock = `

${marker}
tasks.register("verifyAnimationLock", Exec) {
    workingDir rootDir.parentFile
    commandLine "node", "scripts/verify-animation-lock.mjs"
}

tasks.named("preBuild").configure {
    dependsOn("verifyAnimationLock")
}
`;

module.exports = function withAnimationLock(config) {
  return withAppBuildGradle(config, (result) => {
    if (!result.modResults.contents.includes(marker)) {
      result.modResults.contents += gradleBlock;
    }
    return result;
  });
};
