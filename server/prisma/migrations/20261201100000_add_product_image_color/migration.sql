-- AlterTable
ALTER TABLE `product_image` ADD COLUMN `color` VARCHAR(40) NULL;

-- CreateIndex
CREATE UNIQUE INDEX `product_image_product_id_color_key` ON `product_image`(`product_id`, `color`);
