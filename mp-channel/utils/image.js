const { imageHost } = require('../config')

function pic(prompt, size) {
  return imageHost + '?prompt=' + encodeURIComponent(prompt) + '&image_size=' + (size || 'portrait_4_3')
}

module.exports = { pic }
